package pro.bakoai.apipvittransaction.repositories;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.QrTransaction;

import java.util.List;
import java.util.Optional;

@Repository
public interface QrTransactionRepository extends JpaRepository<QrTransaction, Long> {
    Optional<QrTransaction> findByAccountOperation_CodeAndDynamicFalse(String accountOperationCode);
    Optional<QrTransaction> findByAccountOperationAndDynamicFalse(AccountOperation accountOperation);
    Optional<QrTransaction> findByOperatorTransactionId(String operatorTransactionId);

    Optional<QrTransaction> findByAccountOperation_CodeAndDynamicFalseAndTerminalId(String accountOperationCode, String terminalId);
    List<QrTransaction> findAllByAccountOperation_CodeAndDynamicFalse(String accountOperationCode);
}
