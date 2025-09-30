package pro.bakoai.apipvittransaction.repositories;

import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.entities.TransactionTest;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionTestRepository extends JpaRepository<TransactionTest, Long> {
    Optional<TransactionTest> findByOperatorTransactionId(String operationTransactionId);

    Optional<TransactionTest> findByTransactionId(String transactionId);

    Optional<TransactionTest> findByUrlKey(String urlKey);

    Optional<TransactionTest> findByTransactionIdAndAccountOperationMerchantIdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    Optional<TransactionTest> findByTransactionIdAndOperation(String referenceId, TransactionOperation operation);
    Optional<TransactionTest> findByTransactionIdAndOperationAndAccountOperationCode(String referenceId, TransactionOperation operation, String accountOperationCode);

    @Modifying
    @Transactional
    @Query("UPDATE TransactionTest tt SET tt.sms = :sms, tt.merchantResponseCode = :merchantResponseCode WHERE tt.id = :id")
    int updateSmsAndMerchantResponseCode(@Param("id") Long id,
                                         @Param("sms") String sms,
                                         @Param("merchantResponseCode") int merchantResponseCode);

    @Query("SELECT t FROM TransactionTest t WHERE t.status = :status AND t.checked = :checked ORDER BY t.transactionDate ASC")
    List<TransactionTest> findByStatusAndCheckedSorted(
            @Param("status") TransactionStatus transactionStatus,
            @Param("checked") boolean checked,
            Pageable pageable);

    Optional<TransactionTest> findByTransactionIdAndAccountOperation_Merchant_IdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    @Query("SELECT t FROM TransactionTest t " +
            "WHERE t.transactionId = :transactionId " +
            "AND t.accountOperation.merchant.id = :merchantId " +
            "AND t.operation = :operation")
    Optional<TransactionTest> findByTransactionIdAndMerchantAndOperation(
            @Param("transactionId") String transactionId,
            @Param("merchantId") Long merchantId,
            @Param("operation") TransactionOperation operation
    );
}
