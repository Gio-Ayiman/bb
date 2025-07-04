package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.EntityNotFoundException;
import pro.bakoai.apipvittransaction.core.exceptions.NullEntityException;
import pro.bakoai.apipvittransaction.entities.AccountBalanceResponse;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.enums.Sens;
import pro.bakoai.apipvittransaction.repositories.AccountOperationRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@Slf4j
@Transactional
@RequiredArgsConstructor
public class AccountOperationService {
    private final AccountOperationRepository accountOperationRepository;

    public AccountOperation getOne(Long id) {
        log.info("### AccountOperationService.getOne({})", id);

        if (id == null) {
            log.error("### ERROR. AccountOperationService.getOne: id is null");
            throw new NullEntityException(AccountOperation.class);
        }

        return accountOperationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(AccountOperation.class));
    }

    public AccountOperation getOneByCode(String code) {
        log.info("### AccountOperationService.getOneByCode({})", code);

        if (code == null) {
            log.error("### ERROR. AccountOperationService.getOneByAccountNumber: code is null");
            throw new NullEntityException(AccountOperation.class);
        }

        return accountOperationRepository.findByCode(code)
                .orElseThrow(() -> new EntityNotFoundException(AccountOperation.class));
    }

    public AccountOperation getByAlias(String alias) {
        log.info("### AccountOperationService.getByAlias({})", alias);

        return accountOperationRepository.findByAlias(alias)
                .orElseThrow(() -> new EntityNotFoundException(AccountOperation.class));
    }

    public AccountOperation updateBalance(String accountNumber, Double amount, Sens sens) {
        log.info("### AccountOperationService.updateBalance({}, {})", accountNumber, amount);

        if (accountNumber == null) {
            log.error("### ERROR. AccountOperationService.updateBalance: id is null");
            throw new NullEntityException(AccountOperation.class);
        }

        AccountOperation accountOperation = accountOperationRepository.findByCode(accountNumber)
                .orElseThrow(() -> new EntityNotFoundException(AccountOperation.class));

        if (Sens.DEBIT.equals(sens)) {
            accountOperation.setBalance(accountOperation.getBalance() - amount);
        } else {
            accountOperation.setBalance(accountOperation.getBalance() + amount);
        }


        return accountOperationRepository.save(accountOperation);
    }

    public AccountBalanceResponse checkBalance(String operationAccountCode) {
        log.info("### AccountOperationService.checkBalance({})", operationAccountCode);

        if (operationAccountCode == null) {
            log.error("### ERROR. AccountOperationService.checkBalance: operationAccountCode is null");
            throw new NullEntityException(AccountOperation.class);
        }

        AccountOperation accountOperation = getOneByCode(operationAccountCode);
        BigDecimal balance = BigDecimal.valueOf(accountOperation.getBalance())
                .setScale(2, RoundingMode.HALF_UP);

        return AccountBalanceResponse.builder()
                .accountOperation(accountOperation.getCode())
                .balance(balance)
                .build();
    }

}
