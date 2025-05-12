package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.entities.dtos.SystemAccountWithdrawalRequest;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.event.ManualUpdateBalanceSystemAccountEvent;
import pro.bakoai.apipvittransaction.event.SystemAccountAuditCreatedEvent;
import pro.bakoai.apipvittransaction.repositories.SystemAccountRepository;
import pro.bakoai.apipvittransaction.services.fees.airtel.CommissionCreated;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemAccountService {
    private final SystemAccountRepository systemAccountRepository;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private final EntityManager em;

    public Optional<SystemAccount> getAccountByName(String name) {
        log.info("getAccountByName called {}", name);

        return systemAccountRepository.findByName(name);
    }


    public Optional<SystemAccount> getAccountById(Long id) {
        log.info("getAccountById called {}", id);

        return systemAccountRepository.findById(id);
    }

    public Optional<SystemAccount> getAccountByCode(String code) {
        log.info("getAccountByCode called {}", code);

        return systemAccountRepository.findByCode(code);
    }

    @Transactional
    public Optional<SystemAccount> getByOperatorAndTypeTransaction(Operator operator, TransactionOperation operation) {
        log.info("getByOperatorAndTypeTransaction called {}", operator);

        return systemAccountRepository.findByOperatorAndTypeTransaction(operator.name(), operation.name());
    }

    public Optional<SystemAccount> getMoovCommissionAccount() {
        log.info("getMoovCommissionAccount called");

        return systemAccountRepository.findByOperator(Operator.MOOV_MONEY.name());
    }

    public void save(SystemAccount systemAccount) {
        log.info("save called {}", systemAccount);
        systemAccountRepository.save(systemAccount);
    }


    public void withdrawal(SystemAccountWithdrawalRequest request) {
        log.info("withdrawal called {}", request);

        SystemAccount account = getAccountByCode(request.getAccountCode()).orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND, request.getAccountCode()));

        if (request.getAmount().compareTo(account.getBalance()) < 0) {
            log.error("withdrawal called with negative balance");
            throw new UnprocessableOperationException(ErrorEnum.SYSTEM_ACCOUNT_INSUFFICIENT_BALANCE);
        }

        Double balanceBefore = account.getBalance();

        account.setBalance(account.getBalance() - request.getAmount());
        systemAccountRepository.save(account);

        Long nextVal = Helper.getSequenceNextVal(em, SequenceName.COMMISSION_REF_SEQ.getValue());
        String ref = Helper.generateComRef(nextVal);

        Operator operator = Operator.valueOf(account.getOperatorTypeTransaction().getOperator().getCode());

        CommissionCreated commissionCreated = CommissionCreated.builder()
                .commissionReference(ref)
                .commissionDate(LocalDateTime.now())
                .commissionCurrency("XAF")
                .operator(operator)
                .phoneNumber(account.getRepatriationAccountNumber())
                .success(Boolean.TRUE)
                .commissionAmount(request.getAmount())
                .build();

        eventPublisher.publishEvent(new SystemAccountAuditCreatedEvent(this, commissionCreated, RepatriationMode.MANUAL, RepatriationStatus.WAITING, account, Type.DEBIT_COMMISSION, operator, null, LocalDateTime.now(), balanceBefore, account.getBalance()));
    }
}
