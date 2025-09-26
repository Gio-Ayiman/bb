package pro.bakoai.apipvittransaction.event;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.entities.SystemAccountCategory;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.services.SystemAccountCategoryService;
import pro.bakoai.apipvittransaction.services.SystemAccountService;
import pro.bakoai.apipvittransaction.services.fees.airtel.CommissionCreated;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateAccountCommissionBalanceListener {
    private final SystemAccountService systemAccountService;
    private final SystemAccountCategoryService systemAccountCategoryService;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private final EntityManager em;

    /*@Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUpdateAccountCommissionBalance(UpdateAccountCommissionBalanceEvent event) {
        log.info("UpdateAccountCommissionBalanceEvent {}", event.getCommission());

        if (event.getSens().equals(Sens.DEBIT)) {
            log.info("UpdateAccountCommissionBalanceEvent sens DEBIT");

            Optional<SystemAccount> account = systemAccountService.getByOperatorAndTypeTransaction(event.getOperator(), event.getOperation());
            account.ifPresent(systemAccount -> {
                systemAccount.setBalance(systemAccount.getBalance() - event.getCommission());
                systemAccountService.save(systemAccount);
            });

            return;
        }

        Optional<SystemAccountCategory> category = systemAccountCategoryService.getSystemAccountCategoryByName("Commissions");
        category.ifPresent(systemAccountCategory -> {
            log.info("SystemAccountCategory {}", systemAccountCategory.getName());

            Optional<SystemAccount> account;

            if (event.getOperator().equals(Operator.MOOV_MONEY)) {
                account = systemAccountService.getMoovCommissionAccount();
            } else {
                account = systemAccountService.getByOperatorAndTypeTransaction(event.getOperator(), event.getOperation());
            }

            account.ifPresent(systemAccount -> {
                log.info("SystemAccount {}", systemAccount.getCode());

                Double balanceBefore = systemAccount.getBalance();

                systemAccount.setBalance(systemAccount.getBalance() + event.getCommission());
                systemAccountService.save(systemAccount);
                Double balanceAfter = systemAccount.getBalance();

                CommissionCreated commissionCreated = CommissionCreated.builder()
                        .commissionReference(event.getTransactionId())
                        .commissionDate(LocalDateTime.now())
                        .commissionAmount(event.getCommission())
                        .commissionCurrency(event.getCurrency())
                        .phoneNumber(systemAccount.getRepatriationAccountNumber())
                        .success(true)
                        .build();

                if (!event.getType().equals(Type.REFUND_COMMISSION)) eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(this, commissionCreated, RepatriationMode.AUTO, RepatriationStatus.SUCCESS, systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(), event.getTransactionDate(), balanceBefore, balanceAfter));

                if (event.getType().equals(Type.REFUND_COMMISSION)) {
                    commissionCreated.setCommissionReference(generateCommissionReference());
                    eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(this, commissionCreated, RepatriationMode.AUTO, RepatriationStatus.SUCCESS, systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(), event.getTransactionDate(), balanceBefore, balanceAfter));
                    return;
                }

                if (systemAccount.getBalance() > systemAccount.getBalanceThreshold()) {

                    String reference = generateCommissionReference();
                    commissionCreated.setCommissionReference(reference);
                    commissionCreated.setSuccess(false);
                    commissionCreated.setCommissionAmount(systemAccount.getBalance());

                    RepatriationMode mode = systemAccount.isAllowAutoRepatriation() ? RepatriationMode.AUTO : RepatriationMode.MANUAL;
                    balanceAfter = 0.0;

                    eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(this, commissionCreated, mode, RepatriationStatus.WAITING, systemAccount, Type.DEBIT_COMMISSION, event.getOperator(), event.getOperation(), event.getTransactionDate(), systemAccount.getBalance(), balanceAfter));
                    eventPublisher.publishEvent(new UpdateAccountCommissionBalanceEvent(this, commissionCreated.getCommissionAmount(), event.getOperator(), event.getOperation(), null, null, Sens.DEBIT, LocalDateTime.now(), Type.DEBIT_COMMISSION));

                }
            });
        });
    }*/

    /*@Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUpdateAccountCommissionBalance(UpdateAccountCommissionBalanceEvent event) {
        log.info("UpdateAccountCommissionBalanceEvent {}", event.getCommission());

        // 1) Débit simple → on débite le compte et on sort
        if (event.getSens().equals(Sens.DEBIT)) {
            log.info("UpdateAccountCommissionBalanceEvent sens DEBIT");
            systemAccountService.getByOperatorAndTypeTransaction(event.getOperator(), event.getOperation())
                    .ifPresent(systemAccount -> {
                        final double before = systemAccount.getBalance();
                        systemAccount.setBalance(before - event.getCommission());
                        systemAccountService.save(systemAccount);
                        log.info("Commission DEBIT applied. Balance {} -> {}", before, systemAccount.getBalance());
                    });
            return;
        }

        // 2) Crédit / Refund
        systemAccountCategoryService.getSystemAccountCategoryByName("Commissions").ifPresent(systemAccountCategory -> {
            log.info("SystemAccountCategory {}", systemAccountCategory.getName());

            final Optional<SystemAccount> optAccount =
                    (event.getOperator() == Operator.MOOV_MONEY)
                            ? systemAccountService.getMoovCommissionAccount()
                            : systemAccountService.getByOperatorAndTypeTransaction(event.getOperator(), event.getOperation());

            optAccount.ifPresent(systemAccount -> {
                log.info("SystemAccount {}", systemAccount.getCode());

                final double before = systemAccount.getBalance();
                systemAccount.setBalance(before + event.getCommission());
                systemAccountService.save(systemAccount);
                final double after = systemAccount.getBalance();

                final LocalDateTime txDate = event.getTransactionDate() != null
                        ? event.getTransactionDate()
                        : LocalDateTime.now();

                // 2.a) Refund: nouvelle référence, succès, puis exit
                if (event.getType() == Type.REFUND_COMMISSION) {
                    final CommissionCreated refund = CommissionCreated.builder()
                            .commissionReference(generateCommissionReference())
                            .commissionDate(txDate)
                            .commissionAmount(event.getCommission())
                            .commissionCurrency(event.getCurrency())
                            .phoneNumber(systemAccount.getRepatriationAccountNumber())
                            .success(true)
                            .build();

                    eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                            this, refund, RepatriationMode.AUTO, RepatriationStatus.SUCCESS,
                            systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(),
                            txDate, before, after
                    ));
                    return;
                }

                // 2.b) Crédit succès (objet distinct, non muté ensuite)
                final CommissionCreated credit = CommissionCreated.builder()
                        .commissionReference(event.getTransactionId())
                        .commissionDate(txDate)
                        .commissionAmount(event.getCommission())
                        .commissionCurrency(event.getCurrency())
                        .phoneNumber(systemAccount.getRepatriationAccountNumber())
                        .success(true)
                        .build();

                eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                        this, credit, RepatriationMode.AUTO, RepatriationStatus.SUCCESS,
                        systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(),
                        txDate, before, after
                ));

                // 2.c) Seuil dépassé → créer une ligne "WAITING" avec un NOUVEL objet
                if (after > systemAccount.getBalanceThreshold()) {
                    final String outRef = generateCommissionReference();
                    final double toDebit = after; // on sort tout pour ramener à 0

                    final CommissionCreated waiting = CommissionCreated.builder()
                            .commissionReference(outRef)
                            .commissionDate(LocalDateTime.now())
                            .commissionAmount(toDebit)
                            .commissionCurrency(event.getCurrency())
                            .phoneNumber(systemAccount.getRepatriationAccountNumber())
                            .success(false)
                            .build();

                    final RepatriationMode mode = systemAccount.isAllowAutoRepatriation()
                            ? RepatriationMode.AUTO
                            : RepatriationMode.MANUAL;

                    eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                            this, waiting, mode, RepatriationStatus.WAITING,
                            systemAccount, Type.DEBIT_COMMISSION, event.getOperator(), event.getOperation(),
                            txDate, after, 0.0
                    ));

                    // Déclenche le débit pour remettre le solde à 0
                    eventPublisher.publishEvent(new UpdateAccountCommissionBalanceEvent(
                            this, toDebit, event.getOperator(), event.getOperation(),
                            null, null, Sens.DEBIT, LocalDateTime.now(), Type.DEBIT_COMMISSION
                    ));
                }
            });
        });
    }*/


    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUpdateAccountCommissionBalance(UpdateAccountCommissionBalanceEvent event) {
        log.info("UpdateAccountCommissionBalanceEvent {}", event.getCommission());

        final LocalDateTime txDate = event.getTransactionDate() != null
                ? event.getTransactionDate()
                : LocalDateTime.now();

        // 1) Récupération du compte SOUS VERROU EXCLUSIF (PESSIMISTIC_WRITE)
        final Optional<SystemAccount> optAccount = systemAccountService.getByOperatorAndTypeTransaction(event.getOperator(), event.getOperation());

        if (optAccount.isEmpty()) {
            log.warn("Aucun compte système pour operator={}, operation={}", event.getOperator(), event.getOperation());
            return;
        }

        final SystemAccount systemAccount = optAccount.get();
        final double before = systemAccount.getBalance();

        // 2) Débit simple → on applique sous verrou et on sort (pas d'autre event)
        if (event.getSens() == Sens.DEBIT) {
            log.info("UpdateAccountCommissionBalanceEvent sens DEBIT");
            final double toDebit = Math.min(before, event.getCommission()); // garde-fou
            final double after = before - toDebit;

            systemAccount.setBalance(after);
            systemAccountService.save(systemAccount);

            final CommissionCreated debitAudit = CommissionCreated.builder()
                    .commissionReference(event.getTransactionId() != null ? event.getTransactionId() : generateCommissionReference())
                    .commissionDate(txDate)
                    .commissionAmount(toDebit)
                    .commissionCurrency(event.getCurrency())
                    .phoneNumber(systemAccount.getRepatriationAccountNumber())
                    .success(true)
                    .build();

            eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                    this, debitAudit, RepatriationMode.AUTO, RepatriationStatus.SUCCESS,
                    systemAccount, Type.DEBIT_COMMISSION, event.getOperator(), event.getOperation(),
                    txDate, before, after
            ));
            return;
        }

        // 3) Crédit / Refund (toujours sous verrou)
        // 3.a Crédit
        final double afterCredit = before + event.getCommission();
        systemAccount.setBalance(afterCredit);
        systemAccountService.save(systemAccount);

        if (event.getType() == Type.REFUND_COMMISSION) {
            final CommissionCreated refund = CommissionCreated.builder()
                    .commissionReference(generateCommissionReference())
                    .commissionDate(txDate)
                    .commissionAmount(event.getCommission())
                    .commissionCurrency(event.getCurrency())
                    .phoneNumber(systemAccount.getRepatriationAccountNumber())
                    .success(true)
                    .build();

            eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                    this, refund, RepatriationMode.AUTO, RepatriationStatus.SUCCESS,
                    systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(),
                    txDate, before, afterCredit
            ));
            return;
        }

        final CommissionCreated credit = CommissionCreated.builder()
                .commissionReference(event.getTransactionId())
                .commissionDate(txDate)
                .commissionAmount(event.getCommission())
                .commissionCurrency(event.getCurrency())
                .phoneNumber(systemAccount.getRepatriationAccountNumber())
                .success(true)
                .build();

        eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                this, credit, RepatriationMode.AUTO, RepatriationStatus.SUCCESS,
                systemAccount, Type.CREDIT_COMMISSION, event.getOperator(), event.getOperation(),
                txDate, before, afterCredit
        ));

        // 3.b Seuil dépassé → on remet le solde à 0 IMMÉDIATEMENT (même transaction) et on crée la WAITING
        if (afterCredit > systemAccount.getBalanceThreshold()) {
            final double toDebit = afterCredit; // on sort tout
            final String outRef = generateCommissionReference();

            // Remise à zéro atomique (toujours sous verrou)
            systemAccount.setBalance(0.0);
            systemAccountService.save(systemAccount);

            final RepatriationMode mode = systemAccount.isAllowAutoRepatriation()
                    ? RepatriationMode.AUTO : RepatriationMode.MANUAL;

            final CommissionCreated waiting = CommissionCreated.builder()
                    .commissionReference(outRef)
                    .commissionDate(txDate)
                    .commissionAmount(toDebit)
                    .commissionCurrency(event.getCurrency())
                    .phoneNumber(systemAccount.getRepatriationAccountNumber())
                    .success(false)
                    .build();

            // from = afterCredit, to = 0.0
            eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(
                    this, waiting, mode, RepatriationStatus.WAITING,
                    systemAccount, Type.DEBIT_COMMISSION, event.getOperator(), event.getOperation(),
                    txDate, afterCredit, 0.0
            ));

        }
    }

    private String generateCommissionReference() {
        Long nextVal = Helper.getSequenceNextVal(em, SequenceName.COMMISSION_REF_SEQ.getValue());
        return Helper.generateComRef(nextVal);
    }
}
