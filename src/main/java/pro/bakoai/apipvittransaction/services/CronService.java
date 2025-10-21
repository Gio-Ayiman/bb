package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.event.AlertInactiveMerchantsEvent;
import pro.bakoai.apipvittransaction.event.FinalAlertInactiveMerchantsEvent;
import pro.bakoai.apipvittransaction.event.LockMerchantEvent;
import pro.bakoai.apipvittransaction.event.UpdateAccountCommissionBalanceEvent;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionTestRepository;
import pro.bakoai.apipvittransaction.services.fees.CommissionProcessor;
import pro.bakoai.apipvittransaction.services.psig.PsigDailyJob;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CronService {

    private final TransactionRepository transactionRepository;
    private final BalanceService balanceService;
    private final StatusService statusService;
    private final RepatriationService repatriationService;
    private final TransactionTestRepository transactionTestRepository;
    private final TransactionFinalRepository transactionFinalRepository;
    private final List<CommissionProcessor> commissionProcessors;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionHistoryService transactionHistoryService;
    private final PsigDailyJob psigDailyJob;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public void resetSequences() {
        log.info("### CronService.resetSequences() ####");

        for (SequenceName sequenceName : SequenceName.values()) {
            Helper.resetSequence(em, sequenceName, 1L);
        }
    }


    public void proceedUpdate(AccountOperation accountOperation, Double amount, Sens sens, boolean isMerchantFinalTransaction, String transactionIds, TransactionOperation operation) {
        log.debug("CronService.proceedUpdate({}, {}, {}, {})", accountOperation.getCode(), amount, sens, isMerchantFinalTransaction);
        Helper.writeBalanceLog("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")) + "] BALANCE BEFORE " + accountOperation.getCode() + " " + accountOperation.getBalance());
        String logContent = Helper.formatBalanceLogContent(accountOperation.getCode(), transactionIds, amount, sens, operation);
        Helper.writeBalanceLog(logContent);
        AccountOperation account = balanceService.updateBalance(accountOperation.getCode(), amount, sens, isMerchantFinalTransaction);
        Helper.writeBalanceLog("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")) + "] BALANCE AFTER " + account.getCode() + " " + account.getBalance());

    }

    @Transactional
    public void updateAllAccountBalancesWithRepatriations(int limit) {
        Pageable pageable = PageRequest.of(0, limit);

        // Récupérer toutes les transactions normales non vérifiées
        List<Transaction> transactions = transactionRepository.findByStatusAndCheckedSorted(TransactionStatus.SUCCESS, false, pageable);

        // Regrouper par compte et type pour les transactions normales
        Map<AccountOperation, Map<TransactionOperation, List<Transaction>>> groupedTransactions =
                transactions.stream()
                        .collect(Collectors.groupingBy(
                                Transaction::getAccountOperation,
                                Collectors.groupingBy(Transaction::getOperation)
                        ));

        // Traiter les transactions normales
        groupedTransactions.forEach((accountOperation, operationMap) -> {
            operationMap.forEach((operation, transactionList) -> {
                processNormalTransactions(accountOperation, operation, transactionList);

                Map<String, List<Transaction>> byOperator = transactionList.stream()
                        .collect(Collectors.groupingBy(t -> t.getOperator().name()));

                // Pour chaque opérateur, exécuter la logique de commission
                byOperator.forEach((operatorCode, transactionsForOperator) -> {
                    try {
                        Operator operatorEnum = Operator.valueOf(operatorCode);
                        updateSystemAccountCommission(operation, transactionsForOperator, operatorEnum, "XAF");
                    } catch (IllegalArgumentException e) {
                        log.warn("Opérateur inconnu ignoré : {}", operatorCode);
                    }
                });

//                updateSystemAccountCommission(operation, transactionList, Operator.valueOf(accountOperation.getOperator().getCode()), "XAF");
            });
        });

        // Sauvegarder les transactions normales mises à jour
        transactionRepository.saveAll(transactions);

        // Récupérer les transactions de rapatriement non vérifiées
        List<RepatriationTransaction> repatriations = repatriationService.getAllUncheckedRepatriation(pageable);

        // Regrouper par compte pour les rapatriements
        Map<String, List<RepatriationTransaction>> groupedRepatriations =
                repatriations.stream()
                        .collect(Collectors.groupingBy(RepatriationTransaction::getAccountOperationCode));

        // Traiter les rapatriements
        groupedRepatriations.forEach((account, repatriationList) -> {
            AccountOperation accountOperation = repatriationService.getAccountOperation(account);
            processRepatriationTransactions(accountOperation, repatriationList);
        });

        // Sauvegarder les transactions de rapatriement mises à jour
        repatriationService.saveAll(repatriations);
    }

    private void updateSystemAccountCommission(TransactionOperation operation, List<Transaction> transactionList, Operator operator, String currency) {
        Long nextVal = Helper.getSequenceNextVal(em, SequenceName.COMMISSION_REF_SEQ.getValue());
        String reference = Helper.generateComRef(nextVal);

        Double amount = transactionList.stream()
                .mapToDouble(tx -> {
                    try {
                        if(tx.getOperator().equals(Operator.AIRTEL_MONEY) && !operation.equals(TransactionOperation.GIVE_CHANGE)) {
                            return tx.getCpvit();
                        } else {
                            return tx.getFees();
                        }
                    } catch (Exception e) {
                        log.error(e.getMessage());
                        return 0.0;
                    }
                })
                .sum();

        String transactionIds = Helper.getTransactionIdentifiers(transactionList);

        eventPublisher.publishEvent(new UpdateAccountCommissionBalanceEvent(this, amount, operator, operation, currency, reference, Sens.CREDIT, LocalDateTime.now(), Type.CREDIT_COMMISSION));

        Helper.writeSystemAccountBalanceLog("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")) + "] COMMISSION REFERENCE " + reference + ", transactions [" + transactionIds + "]");

    }

    @Transactional
    public void updateAccountTestBalances(int limit) {
        Pageable pageable = PageRequest.of(0, limit);

        List<TransactionTest> transactions = transactionTestRepository.findByStatusAndCheckedSorted(TransactionStatus.SUCCESS, false, pageable);
        Map<AccountOperation, Map<TransactionOperation, List<TransactionTest>>> groupedTransactions =
                transactions.stream()
                        .collect(Collectors.groupingBy(
                                TransactionTest::getAccountOperation,
                                Collectors.groupingBy(TransactionTest::getOperation)
                        ));


        groupedTransactions.forEach((accountOperation, operationMap) -> {
            operationMap.forEach((operation, transactionList) -> {
                Double totalAmount = transactionList.stream()
                        .mapToDouble(TransactionTest::getAmountReversed)
                        .sum();

                Sens sens = operation == TransactionOperation.PAYMENT ? Sens.CREDIT : Sens.DEBIT;
                balanceService.updateBalance(accountOperation.getCode(), totalAmount, sens, false);
                transactionList.forEach(transaction -> transaction.setChecked(true));
                transactionTestRepository.saveAll(transactionList);
            });
        });


    }


    private void processNormalTransactions(AccountOperation accountOperation, TransactionOperation operation, List<Transaction> transactionList) {
        // Calculer le total des montants
        double totalAmount = transactionList.stream()
                .mapToDouble(Transaction::getAmountReversed)
                .sum();

        // Collecter les IDs des transactions affectées
        String transactionIds = Helper.getTransactionIdentifiers(transactionList);

        // Déterminer le sens (crédit ou débit)
        Sens sens = (operation == TransactionOperation.PAYMENT || operation == TransactionOperation.PHYSICAL_PAYMENT) ? Sens.CREDIT : Sens.DEBIT;


        // Appeler proceedUpdate pour mettre à jour le solde
        proceedUpdate(accountOperation, totalAmount, sens, false, transactionIds, operation);

        // Marquer les transactions comme vérifiées
        transactionList.forEach(transaction -> transaction.setChecked(true));
    }


    private void processRepatriationTransactions(AccountOperation accountOperation, List<RepatriationTransaction> repatriationList) {
        // Calculer le total des montants
        double totalAmount = repatriationList.stream()
                .mapToDouble(RepatriationTransaction::getAmount)
                .sum();

        // Collecter les IDs des transactions affectées
        String transactionIds = repatriationList.stream()
                .map(RepatriationTransaction::getRepatriationTransactionId)
                .collect(Collectors.joining(", "));

        // Appeler proceedUpdate pour débiter le compte
        proceedUpdate(accountOperation, totalAmount, Sens.DEBIT, false, transactionIds, TransactionOperation.GIVE_CHANGE);

        // Marquer les transactions comme vérifiées
        repatriationList.forEach(repatriation -> repatriation.setChecked(true));
    }


    public void checkFailedTransaction(int limit, int hoursAgo) {
        log.debug("### CronService.checkFailedTransaction()");

        Pageable pageable = PageRequest.of(0, limit);

        LocalDateTime hours = LocalDateTime.now().minusHours(hoursAgo);
        List<Transaction> transactions = transactionRepository.findAllByStatus(TransactionStatus.FAILED, hours, pageable);

        transactions.forEach(transaction -> {
            TransactionStatus status = statusService.getStatus(transaction);

            if (status.equals(TransactionStatus.FAILED)) {
                transaction.setChecked(true);
                transactionRepository.save(transaction);
            }
        });
    }

    public void processWaitingRepatriation(int limit) {
        log.debug("### CronService.processWaitingRepatriation({})", limit);

        Pageable pageable = PageRequest.of(0, limit);
        repatriationService.processWaitingRepatriation(pageable);
    }

    public void updateRealOperatorTransactionId(int limit) {
        log.debug("### CronService.updateRealOperatorTransactionId({})", limit);

        Pageable pageable = PageRequest.of(0, limit);

        List<TransactionFinal> transactions = transactionFinalRepository.findAllByRealOperatorTransactionIdIsNull(pageable);

        List<TransactionFinal> transactionsToUpdate = new ArrayList<>();

        transactions.forEach(transaction -> {
            String realOperatorId = statusService.getRealOperatorTransactionId(transaction);
            transaction.setRealOperatorTransactionId(realOperatorId);
            transactionsToUpdate.add(transaction);
        });

        transactionFinalRepository.saveAll(transactionsToUpdate);
    }

    public void proceedRepatriationCommission() {
        log.info("### CronService.proceedRepatriationCommission() ###");

        CommissionProcessor airtelProcessor = getProcessor();
        airtelProcessor.processCommission();
    }

    public void proceedRepatriationCommission(int limit, String phoneNumber, String type, TransactionOperation operation, String amount) {
        log.info("proceedRepatriationCommission {} {}", phoneNumber, amount);
    }


    private CommissionProcessor getProcessor() {
        String method = "STANDARD";

        return commissionProcessors.stream()
                .filter(p -> p.supports(Operator.AIRTEL_MONEY) && p.supportsMethod(method))
                .findFirst()
                .orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR));
    }

    public void lockMerchant(int days) {
        log.info("lockMerchant({})", days);

        eventPublisher.publishEvent(new LockMerchantEvent(this, days));
    }

    @Async
    @Transactional
    public void archiveOldTransactions(int limitMonth, int limitTrans) {
        log.info("archiveOldTransactions(limitMonth={}, limitTrans={})", limitMonth, limitTrans);
        int affected = transactionHistoryService.archiveOldTransactions(limitMonth, limitTrans);
        log.info("Archived {} transaction(s).", affected);
    }

    @Async
    @Transactional
    public void archiveOldTransactionsToHistory(int limitDays, int limitTrans) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(limitDays);
        int updated = transactionFinalRepository.archiveTransactionsOlderThan(threshold, limitTrans);
        log.info("Archived {} transaction(s) older than {}", updated, threshold);
    }

    public void alertInactiveMerchants(int inactivityDays, int daysToPrevent) {
        eventPublisher.publishEvent(new AlertInactiveMerchantsEvent(this, inactivityDays, daysToPrevent));
    }

    public void sendFinalInactiveMerchants(int inactivityDays, int fromDaysBeforeDeactivation, int toDaysBeforeDeactivation) {
        eventPublisher.publishEvent(new FinalAlertInactiveMerchantsEvent(this, inactivityDays, fromDaysBeforeDeactivation, toDaysBeforeDeactivation));
    }

    public void downloadPsigFile() {
        log.info("downloadPsigFile()");
        psigDailyJob.hourlyJob();
    }

    public void reconcilePsigFile() {
        log.info("reconcilePsigFile()");
        psigDailyJob.endOfDayJob();
    }
}
