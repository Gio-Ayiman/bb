package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionFinalRepository extends JpaRepository<TransactionFinal, Long> {
    Optional<TransactionFinal> findByTransactionId(String transactionId);

    Optional<TransactionFinal> findByTransactionIdAndAccountOperationMerchantIdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    List<TransactionFinal> findAllByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    Optional<TransactionFinal> findByTransactionIdAndOperation(String referenceId, TransactionOperation operation);

    Optional<TransactionFinal> findByTransactionIdAndOperationAndAccountOperationCode(String referenceId, TransactionOperation operation, String accountOperationCode);

    List<TransactionFinal> findAllByRepatriationIsDone(Boolean status);
    List<TransactionFinal> findAllByRepatriationIsDoneAndStatus(Boolean status, TransactionStatus transactionStatus);

    Optional<TransactionFinal> findByOperatorTransactionId(String transactionReference);

    List<TransactionFinal> findAllByRealOperatorTransactionIdIsNull(Pageable pageable);

    List<TransactionFinal> findAllByOperatorAndCommissionChecked(Operator operator, boolean b);

    List<TransactionFinal> findAllByOperatorAndCommissionCheckedAndTransactionDateBetween(Operator operator, boolean b, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);

    List<TransactionFinal> findAllByOperatorAndCommissionCheckedAndOperationAndTransactionDateBetween(Operator operator, boolean b, TransactionOperation transactionOperation, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);

    @Modifying
    @Query("UPDATE TransactionFinal t SET t.archivedHistory = true WHERE t.transactionDate < :threshold AND t.archivedHistory = false")
    int archiveTransactionsOlderThan(@Param("threshold") LocalDateTime threshold);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE transaction_final tf
        SET archived_history = TRUE
        WHERE tf.id IN (
            SELECT id
            FROM transaction_final
            WHERE transaction_date < :threshold
              AND COALESCE(archived_history, FALSE) = FALSE
            ORDER BY transaction_date ASC
            LIMIT :limitTrans
        )
        """, nativeQuery = true)
    int archiveTransactionsOlderThan(@Param("threshold") LocalDateTime threshold,
                                     @Param("limitTrans") int limitTrans);

    Optional<TransactionFinal> findByPurchaseReference(String transactionId);

    List<TransactionFinal> findAllByTransactionDateBetweenAndApiSourceAndStatus(LocalDateTime start, LocalDateTime end, ApiSource apiSource, TransactionStatus status);


    @Query("""
    SELECT t FROM TransactionFinal t
    WHERE t.status = :status AND t.transactionDate BETWEEN :from AND :to AND t.apiSource = :apiSource
  """)
    List<TransactionFinal> findAllByStatusAndDateBetween(TransactionStatus status, LocalDateTime from, LocalDateTime to, ApiSource apiSource);
    Optional<TransactionFinal> findByTransactionIdAndAccountOperation_Merchant_IdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    @Query("SELECT t FROM TransactionFinal t " +
            "WHERE t.transactionId = :transactionId " +
            "AND t.accountOperation.merchant.id = :merchantId " +
            "AND t.operation = :operation")
    Optional<TransactionFinal> findByTransactionIdAndMerchantAndOperation(
            @Param("transactionId") String transactionId,
            @Param("merchantId") Long merchantId,
            @Param("operation") TransactionOperation operation
    );
}
