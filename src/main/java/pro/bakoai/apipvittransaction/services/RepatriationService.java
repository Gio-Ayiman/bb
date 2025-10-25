package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.RepatriationAccountType;
import pro.bakoai.apipvittransaction.entities.request.ValidateRepatriationRequest;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.event.UpdateAutoRepatriationDoneEvent;
import pro.bakoai.apipvittransaction.event.UpdateBalanceEvent;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.http.entities.request.TransactionMoovRequest;
import pro.bakoai.apipvittransaction.http.entities.response.TransactionMoovResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.mappers.RepatriationMapper;
import pro.bakoai.apipvittransaction.repositories.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RepatriationService {
    private final RepatriationAccountRepository repatriationAccountRepository;
    private final RepatriationRequestRepository repatriationRequestRepository;
    private final AccountOperationRepository accountOperationRepository;
    private final RepatriationTransactionRepository repatriationTransactionRepository;
    private final RepatriationAccountTypeRepo repatriationAccountTypeRepository;
    private final FeeScheduleService feeScheduleService;
    private final AirtelService airtelService;
    private final MoovService moovService;
    private final RepatriationMapper repatriationMapper;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final TransactionRepository transactionRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public void validateRepatriationRequest(ValidateRepatriationRequest validateRepatriationRequest) {
        log.info("### RepatriationService.validateRepatriationRequest({}) ###", validateRepatriationRequest);

        RepatriationRequest repatriationRequest = repatriationRequestRepository.findByReference(validateRepatriationRequest.getReference())
                .orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND));

        AccountOperation accountOperation = accountOperationRepository.findById(repatriationRequest.getOperationAccountId())
                .orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND));

        RepatriationAccount repatriationAccount = repatriationAccountRepository.findById(repatriationRequest.getRepatriationAccountId())
                .orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND));


        proceedRepatriation(
                accountOperation,
                repatriationAccount,
                repatriationRequest.getAmount(),
                repatriationRequest.getId(),
                repatriationRequest.getReference(),
                RepatriationMode.MANUAL,
                null
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void autoRepatriation(String accountOperationCode, Double transactionAmount, String transactionReference, Double previousBalance) {
        log.info("### RepatriationService.autoRepatriation({}, {}, {}) ###", accountOperationCode, transactionAmount, transactionReference);

        updateTransactionRepatriationStatus(Boolean.FALSE, transactionReference);

        AccountOperation accountOperation = accountOperationRepository.findByCode(accountOperationCode)
                .orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND));

        if (accountOperation.isAutoRepatriation()) {
            if (!Helper.isRepatriationAccountIsMerchant(entityManager, accountOperation)) {
                RepatriationAccount repatriationAccount = accountOperation.getRepatriationAccount();

                if (repatriationAccount == null) {
                    log.error("Repatriation account is null for operation account code {}", accountOperationCode);
                    return;
                }

                proceedRepatriation(
                        accountOperation,
                        repatriationAccount,
                        transactionAmount,
                        null,
                        transactionReference,
                        RepatriationMode.AUTO,
                        previousBalance
                );
            }
        }
    }


    private void proceedRepatriation(AccountOperation accountOperation, RepatriationAccount repatriationAccount, Double amount, Long repatriationRequestId, String reference, RepatriationMode repatriationMode, Double previousBalance) {
        log.info("### RepatriationService.proceedRepatriation({}, {}) ####", reference, accountOperation.getCode());

        Double fees = getFees(repatriationAccount.getRepatriationAccountType().getId(), amount);
        String transType = getType(repatriationAccount);


        if (!isAccountOk(repatriationAccount) || repatriationHasBeenDone(reference)) {
            log.error("Account isn't ok or repatriation has been done");
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }

        Double currentBalance = Helper.getCurrentAccountBalance(entityManager, accountOperation);
        if (repatriationMode.equals(RepatriationMode.AUTO)) {
            if (!amountHasReachedThreshold(currentBalance, accountOperation.getRepatriationThresholdAmount())) {
                log.error("Threshold hasn't reached");
                return;
            }
        }

        if (!(currentBalance >= amount)) {
            log.error("Insufficient funds for repatriation request for repatriation with reference {}", reference);
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }

        if (!canRepatriate(repatriationAccount, amount, accountOperation)) {
            log.error("Account operation can't repatriate amount");
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }

        if (repatriationMode.equals(RepatriationMode.AUTO)) {
            applicationEventPublisher.publishEvent(new UpdateAutoRepatriationDoneEvent(this, reference, Boolean.FALSE));
        }

        Operator operator = Helper.getGabonRightOperator(repatriationAccount.getAccountNumber());
        switchOperator(operator, accountOperation, repatriationAccount, amount, fees, repatriationRequestId, reference, repatriationMode, transType, null);
    }

    private boolean repatriationHasBeenDone(String repatriationRequestReference) {
        log.info("check if repatriation has been done for transaction {}", repatriationRequestReference);

        Optional<RepatriationTransaction> repatriationTransaction = repatriationTransactionRepository.findByRepatriationRequestReferenceAndStatus(repatriationRequestReference, TransactionStatus.SUCCESS.name());

        return repatriationTransaction.isPresent();
    }

    private void switchOperator(Operator operator, AccountOperation accountOperation, RepatriationAccount repatriationAccount, Double amount, Double fees, Long repatriationRequestId, String reference, RepatriationMode repatriationMode, String transType, String repatriationReference) {
        log.info("### RepatriationService.switchOperator({}, {}, {})", accountOperation.getCode(), amount, operator);
        String repatriationTransactionId = repatriationReference != null ? repatriationReference : generateRef();

        saveRepatriation(
                repatriationRequestId,
                RepatriationStatus.WAITING.name(),
                reference,
                repatriationMode,
                amount,
                repatriationAccount.getAccountNumber(),
                repatriationAccount,
                fees,
                repatriationTransactionId,
                accountOperation.getCode()
        );

        if (repatriationMode.equals(RepatriationMode.MANUAL)) {
            RepatriationRequest repatriationRequest = repatriationRequestRepository.findByReference(reference).orElseThrow();
            repatriationRequestRepository.save(repatriationRequest);
        }
    }

    private boolean amountHasReachedThreshold(Double previousBalance, Double threshold) {
        boolean amountHasThreshold = previousBalance > threshold;

        log.info("Amount has threshold {}", amountHasThreshold);
        log.info("Threshold account operation {}", threshold);
        log.info("Previous balance {}", previousBalance);

        return amountHasThreshold;
    }

    private boolean isAccountOk(RepatriationAccount repatriationAccount) {

        if (!repatriationAccount.isActive()) {
            log.error("Repatriation account with code {} is not active", repatriationAccount.getCode());
            return false;
        }

        return true;
    }

    public Double getFees(Long repatriationAccountTypeId, Double amount) {
        log.info("### RepatriationService.getFees({}, {})", repatriationAccountTypeId, amount);

        RepatriationAccountType accountType = repatriationAccountTypeRepository.findById(repatriationAccountTypeId).orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND));

        return feeScheduleService.repatriationFessScheduleCalculation(accountType, amount);
    }


    public void recallRepatriation() {
        /*log.info("### RepatriationService.recallRepatriation() ###");

        List<TransactionFinal> transactions = transactionFinalRepository.findAllByRepatriationIsDoneAndStatus(Boolean.FALSE, TransactionStatus.SUCCESS);

        transactions.forEach(transaction -> {
            List<RepatriationTransaction> repatriations = repatriationTransactionRepository.findByRepatriationRequestReference(transaction.getOperatorTransactionId());

            Optional<RepatriationTransaction> lastAttempt = repatriations.stream()
                    .max(Comparator.comparing(RepatriationTransaction::getTransactionDate));


            if (lastAttempt.isPresent() && lastAttempt.get().getStatus().equals(TransactionStatus.FAILED.name())) {
                RepatriationTransaction lastTransaction = lastAttempt.get();

                if (canRelance(lastTransaction.getRepatriationTransactionId())) {
                    try {
                        log.info("Retrying repatriation for transaction: {}", lastTransaction.getRepatriationTransactionId());

                        Optional<AccountOperation> accountOperation = accountOperationRepository.findByCode(transaction.getAccountOperation().getCode());

                        TransactionStatus status = statusService.getStatus(lastAttempt.get().getRepatriationTransactionId(), transaction.getOperator(), TransactionOperation.GIVE_CHANGE);


                        if (accountOperation.isPresent()) {
                            log.info("Account operation is present {}", accountOperation.get().getCode());
                            if (status.equals(TransactionStatus.SUCCESS)) {
                                updateRepatriationStatus(lastAttempt.get(), status);
                                applicationEventPublisher.publishEvent(new UpdateBalanceEvent(this, accountOperation.get(), transaction.getAmountReversed(), Sens.DEBIT, false));
                                applicationEventPublisher.publishEvent(new UpdateAutoRepatriationDoneEvent(this, transaction.getOperatorTransactionId(), Boolean.TRUE));
                            }

                            if (status.equals(TransactionStatus.AMBIGUOUS)) {
                                updateRepatriationStatus(lastAttempt.get(), status);
                            }

                            if (status.equals(TransactionStatus.FAILED)) {
                                Double fees = getFees(accountOperation.get().getRepatriationAccount().getRepatriationAccountType().getId(), transaction.getAmountReversed());

                                if (accountOperation.get().getBalance() > (transaction.getAmountReversed() + fees)) {
                                    return;
                                }

                                String newReference = "R" + lastTransaction.getRepatriationTransactionId();
                                if (canRelance(lastTransaction.getRepatriationTransactionId())) {
                                    log.info("Can relance ", lastTransaction.getRepatriationTransactionId());
                                    switchOperator(
                                            transaction.getOperator(),
                                            accountOperation.get(),
                                            accountOperation.get().getRepatriationAccount(),
                                            transaction.getAmountReversed(),
                                            fees,
                                            null,
                                            transaction.getOperatorTransactionId(),
                                            RepatriationMode.AUTO,
                                            null,
                                            newReference + lastAttempt.get().getRepatriationTransactionId()
                                    );
                                }

                            }

                        }

                    } catch (Exception e) {
                        log.error("## Error on recall repatriation", e);
                    }
                }
            }
        });*/

    }


    private DisbursementResponse airtelRepatriation(String accountNumber, Double amount, String transType, String repatriationReference) {
        DisbursementAirtelRequest disbursementAirtelRequest = DisbursementAirtelRequest.builder()
                .xCountry(Const.GA_COUNTRY)
                .msisdn(accountNumber)
                .currency(Const.XAF_CURRENCY)
                .amount(amount)
                .reference(repatriationReference)
                .transactionId(repatriationReference)
                .type(transType)
                .build();

        return airtelService.disbursement(disbursementAirtelRequest, Const.GA_COUNTRY, Const.XAF_CURRENCY);
    }

    private TransactionMoovResponse moovRepatriation(String accountNumber, Double amount, String reference, String repatriationReference) {
        TransactionMoovRequest transactionMoovRequest = TransactionMoovRequest.builder()
                .transactionId(repatriationReference)
                .customerPhoneNumber(accountNumber)
                .amount(amount)
                .merchantReference(reference)
                .currency(Const.XAF_CURRENCY)
                .userInformation(String.format(Const.REPATRIATION, accountNumber))
                .ownerCharge(TransactionCharge.CUSTOMER.name())
                .transactionType(TransactionOperation.GIVE_CHANGE)
                .build();

        return moovService.createTransaction(transactionMoovRequest);
    }

    private void updateRepatriationStatus(RepatriationTransaction repatriation, TransactionStatus status) {
        log.info("update repatriation status {} {}", repatriation.getRepatriationTransactionId(), status);

        repatriation.setStatus(status.name());
        repatriationTransactionRepository.save(repatriation);
    }

    private void updateOperationAccountBalance(AccountOperation accountOperation, Double amount) {
        log.info("updateBalance({})", amount);
        accountOperation.setBalance(accountOperation.getBalance() - amount);
        log.info("current balance {}", accountOperation.getBalance());
        accountOperationRepository.save(accountOperation);
        log.info("balance avec repatriation {}", accountOperation.getBalance());
    }

    private String generateRef() {
        return Helper.generateUniqueTransRef(Const.REPATRIATION_CODE, repatriationRequestRepository.findNextRepatriationRefSeq());
    }

    private String getType(RepatriationAccount repatriationAccount) {
        log.info("#### RepatriationAccountService.getType({}) : Get type ###", repatriationAccount.getId());

        return Helper.getTypeByRepatriationAccount(repatriationAccount);
    }


    private String getTransTypeByOperator(RepatriationOperator operator, String code) {
        log.info("#### RepatriationAccountService.getTransTypeByOperator({}) : Get type ###", operator.getId());

        if ((operator.getName().equals("AIRTEL MONEY") || operator.getName().equals("MOOV MONEY")) && code.equals("B2B"))
            return code;
        else return "B2C";
    }

    /*public boolean canRepatriate(RepatriationAccount repatriationAccount, Double transactionAmount, AccountOperation accountOperation) {
        LocalDateTime now = LocalDateTime.now();

        // Calculer le montant rapatrié aujourd'hui
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();

        double totalDailyRepatriation = repatriationTransactionRepository
                .findByAccount_IdAndTransactionDateBetween(repatriationAccount.getId(), startOfDay, now)
                .stream()
                .mapToDouble(RepatriationTransaction::getAmount)
                .sum();
        log.info("Total daily repatriation {}", totalDailyRepatriation);

        // Calculer le montant rapatrié cette semaine
        LocalDateTime startOfWeek = now.minusDays(7).toLocalDate().atStartOfDay();

        double totalWeeklyRepatriation = repatriationTransactionRepository
                .findByAccount_IdAndTransactionDateBetween(repatriationAccount.getId(), startOfWeek, now)
                .stream()
                .mapToDouble(RepatriationTransaction::getAmount)
                .sum();
        log.info("Total weekly repatriation {}", totalWeeklyRepatriation);

        // Calculer le montant rapatrié ce mois-ci
        LocalDateTime startOfMonth = now.withDayOfMonth(1).toLocalDate().atStartOfDay();

        double totalMonthlyRepatriation = repatriationTransactionRepository
                .findByAccount_IdAndTransactionDateBetween(repatriationAccount.getId(), startOfMonth, now)
                .stream()
                .mapToDouble(RepatriationTransaction::getAmount)
                .sum();
        log.info("Total monthly repatriation {}", totalMonthlyRepatriation);


        RepatriationAccountType accountType = repatriationAccount.getRepatriationAccountType();

        // Vérifier les limites journalières, hebdomadaires et mensuelles
        boolean canRepatriateToday = ((totalDailyRepatriation + transactionAmount) <= accountType.getMaxAmountPerDay()) && ((totalDailyRepatriation + transactionAmount)) <= accountOperation.getMaxAmountRepatriationPerDay();
        log.info("CanRepatriateToday {}", canRepatriateToday);
        boolean canRepatriateThisWeek = ((totalWeeklyRepatriation + transactionAmount) <= accountType.getMaxAmountPerWeek()) && ((totalWeeklyRepatriation + transactionAmount) <= accountOperation.getMaxAmountRepatriationPerWeek());
        log.info("CanRepatriateThisWeek {}", canRepatriateThisWeek);
        boolean canRepatriateThisMonth = ((totalMonthlyRepatriation + transactionAmount) <= accountType.getMaxAmountPerMonth()) && ((totalMonthlyRepatriation + transactionAmount) <= accountOperation.getMaxAmountRepatriationPerMonth());
        log.info("CanRepatriateThisMonth {}", canRepatriateThisMonth);

        return canRepatriateToday && canRepatriateThisWeek && canRepatriateThisMonth;
    }*/

    public boolean canRepatriate(RepatriationAccount repatriationAccount,
                                 Double transactionAmount,
                                 AccountOperation accountOperation) {

        // Statuts à considérer
        List<String> statuses = List.of(
                RepatriationStatus.WAITING.name(),
                RepatriationStatus.PENDING.name(),
                RepatriationStatus.SUCCESS.name(),
                RepatriationStatus.AMBIGUOUS.name()
        );

        LocalDateTime now = LocalDateTime.now();

        // Fenêtres temporelles avec borne supérieure EXCLUSIVE pour éviter le double comptage
        LocalDateTime startOfDay   = now.toLocalDate().atStartOfDay();
        LocalDateTime endOfDayExcl = startOfDay.plusDays(1);

        // Semaine ISO: lundi 00:00 -> lundi suivant 00:00
        LocalDateTime startOfWeek   = now.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                .toLocalDate().atStartOfDay();
        LocalDateTime endOfWeekExcl = startOfWeek.plusWeeks(1);

        LocalDateTime startOfMonth   = now.withDayOfMonth(1).toLocalDate().atStartOfDay();
        LocalDateTime endOfMonthExcl = startOfMonth.plusMonths(1);

        Long accountId = repatriationAccount.getId();

        double totalDailyRepatriation = repatriationTransactionRepository
                .sumAmountByAccountAndStatusesBetweenDates(accountId, statuses, startOfDay, endOfDayExcl);
        log.info("Total daily repatriation {}", totalDailyRepatriation);

        double totalWeeklyRepatriation = repatriationTransactionRepository
                .sumAmountByAccountAndStatusesBetweenDates(accountId, statuses, startOfWeek, endOfWeekExcl);
        log.info("Total weekly repatriation {}", totalWeeklyRepatriation);

        double totalMonthlyRepatriation = repatriationTransactionRepository
                .sumAmountByAccountAndStatusesBetweenDates(accountId, statuses, startOfMonth, endOfMonthExcl);
        log.info("Total monthly repatriation {}", totalMonthlyRepatriation);

        RepatriationAccountType accountType = repatriationAccount.getRepatriationAccountType();

        boolean canRepatriateToday = (totalDailyRepatriation + transactionAmount) <= accountType.getMaxAmountPerDay()
                && (totalDailyRepatriation + transactionAmount) <= accountOperation.getMaxAmountRepatriationPerDay();
        log.info("CanRepatriateToday {}", canRepatriateToday);

        boolean canRepatriateThisWeek = (totalWeeklyRepatriation + transactionAmount) <= accountType.getMaxAmountPerWeek()
                && (totalWeeklyRepatriation + transactionAmount) <= accountOperation.getMaxAmountRepatriationPerWeek();
        log.info("CanRepatriateThisWeek {}", canRepatriateThisWeek);

        boolean canRepatriateThisMonth = (totalMonthlyRepatriation + transactionAmount) <= accountType.getMaxAmountPerMonth()
                && (totalMonthlyRepatriation + transactionAmount) <= accountOperation.getMaxAmountRepatriationPerMonth();
        log.info("CanRepatriateThisMonth {}", canRepatriateThisMonth);

        return canRepatriateToday && canRepatriateThisWeek && canRepatriateThisMonth;
    }


    private boolean canRelance(String reference) {
        long countR = reference.chars().filter(ch -> ch == 'R').count();
        return countR <= 6;
    }

    private void updateTransactionRepatriationStatus(Boolean status, String transactionReference) {
        Optional<Transaction> transactionFinal = transactionRepository.findByOperatorTransactionId(transactionReference);

        transactionFinal.ifPresent(aFinal -> {
            aFinal.setRepatriationIsDone(status);
            transactionRepository.save(aFinal);
        });
    }

    private RepatriationTransaction createNewRepatriationTransaction(RepatriationTransaction lastTransaction) {
        String newReference = "R" + lastTransaction.getRepatriationTransactionId();

        return RepatriationTransaction.builder()
                .repatriationRequestId(lastTransaction.getRepatriationRequestId())
                .repatriationRequestReference(lastTransaction.getRepatriationRequestReference())
                .repatriationTransactionId(newReference)
                .amount(lastTransaction.getAmount())
                .fees(lastTransaction.getFees())
                .phoneNumber(lastTransaction.getPhoneNumber())
                .account(lastTransaction.getAccount())
                .repatriationMode(lastTransaction.getRepatriationMode())
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private void publishUpdateBalance(AccountOperation accountOperation, Double amount, Sens sens, boolean isMerchantFinalTransaction) {
        applicationEventPublisher.publishEvent(new UpdateBalanceEvent(this, accountOperation, amount, sens, isMerchantFinalTransaction));
    }

    private void saveRepatriation(
            Long repatriationRequestId,
            String status,
            String repatriationRequestReference,
            RepatriationMode repatriationMode,
            Double amount,
            String phoneNumber,
            RepatriationAccount repatriationAccount,
            Double fees,
            String repatriationReference,
            String accountOperationCode
    ) {
        RepatriationTransaction repatriationTransaction = repatriationMapper.toRepatriationTransaction(
                repatriationRequestId,
                status,
                repatriationRequestReference,
                repatriationMode,
                amount,
                phoneNumber,
                repatriationAccount,
                fees,
                repatriationReference,
                accountOperationCode
        );

        repatriationTransactionRepository.save(repatriationTransaction);
    }


    public void processWaitingRepatriation(Pageable pageable) {
        log.debug("### RepatriationService.processWaitingRepatriation()");


        List<RepatriationTransaction> transactions = repatriationTransactionRepository.findAllByStatus(RepatriationStatus.WAITING.name(), pageable);


        transactions.forEach(transaction -> {
            try {
                Operator operator = Helper.getGabonRightOperator(transaction.getPhoneNumber());

                if (operator != Operator.UNKNOWN) {

                    String transType = getType(transaction.getAccount());

                    transaction.setStatus(RepatriationStatus.PENDING.name());
                    repatriationTransactionRepository.save(transaction);

                    switch (operator) {
                        case AIRTEL_MONEY -> {
                            log.info("AIRTEL REPATRIATION {}", transaction.getRepatriationTransactionId());
                            DisbursementResponse response = airtelRepatriation(transaction.getAccount().getAccountNumber(), transaction.getAmount(), transType, transaction.getRepatriationTransactionId());

                            if (response.getStatus() != null) {
                                transaction.setStatus(response.getStatus().getStatus().name());
                                transaction.setOperatorMessage(response.getStatus().getMessage());

                                if (transaction.getRepatriationMode().equals(RepatriationMode.MANUAL) && !response.getStatus().getStatus().equals(TransactionStatus.AMBIGUOUS)) {
                                    RepatriationRequest repatriationRequest = repatriationRequestRepository.findByReference(transaction.getRepatriationRequestReference()).orElseThrow();
                                    repatriationRequest.setStatus(response.getStatus().getStatus().name());
                                    repatriationRequestRepository.save(repatriationRequest);
                                }
                            } else {
                                transaction.setStatus(RepatriationStatus.AMBIGUOUS.name());
                            }

                        }
                        case MOOV_MONEY -> {
                            log.info("MOOV REPATRIATION {}", transaction.getRepatriationTransactionId());
                            TransactionMoovResponse response = moovRepatriation(transaction.getAccount().getAccountNumber(), transaction.getAmount(), transaction.getRepatriationRequestReference(), transaction.getRepatriationTransactionId());

                            if (response.getStatus() != null) {
                                transaction.setStatus(response.getStatus());
                                transaction.setOperatorMessage(response.getMessage());
                                if (transaction.getRepatriationMode().equals(RepatriationMode.MANUAL) && !response.getStatus().equals(RepatriationStatus.AMBIGUOUS.name())) {
                                    RepatriationRequest repatriationRequest = repatriationRequestRepository.findByReference(transaction.getRepatriationRequestReference()).orElseThrow();
                                    repatriationRequest.setStatus(response.getStatus());
                                    repatriationRequestRepository.save(repatriationRequest);
                                }
                            } else {
                                transaction.setStatus(RepatriationStatus.AMBIGUOUS.name());
                            }

                        }
                    }
                    repatriationTransactionRepository.save(transaction);
                }
            } catch (Exception e) {
                log.error("An exception occurred on cron repatriation", e);
                transaction.setStatus(TransactionStatus.AMBIGUOUS.name());
                repatriationTransactionRepository.save(transaction);
            }
        });
    }

    public List<RepatriationTransaction> getAllUncheckedRepatriation(Pageable pageable) {
        return repatriationTransactionRepository.findAllByCheckedAndStatus(false, RepatriationStatus.SUCCESS.name(), pageable);
    }

    public AccountOperation getAccountOperation(String code) {
        return accountOperationRepository.findByCodeWithLock(code);
    }

    public void saveAll(List<RepatriationTransaction> repatriations) {
        repatriationTransactionRepository.saveAll(repatriations);
    }
}
