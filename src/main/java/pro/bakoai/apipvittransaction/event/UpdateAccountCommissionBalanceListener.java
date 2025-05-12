package pro.bakoai.apipvittransaction.event;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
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

    @Async
    @EventListener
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
    }

    private String generateCommissionReference() {
        Long nextVal = Helper.getSequenceNextVal(em, SequenceName.COMMISSION_REF_SEQ.getValue());
        return Helper.generateComRef(nextVal);
    }
}
