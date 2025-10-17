package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTransactionId(String transactionId);

    Optional<Transaction> findByTransactionIdAndAccountOperationMerchantIdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);
    Optional<Transaction> findByTransactionIdAndAccountOperation_Merchant_IdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    Optional<Transaction> findByOperatorTransactionId(String transactionRef);

    @Query(value = "select nextval('transaction_ref_seq')", nativeQuery = true)
    Long findNextTransactionRefSeq();

    Optional<Transaction> findByUrlKey(String url);

    Optional<Transaction> findByTransactionIdAndOperation(String referenceId, TransactionOperation operation);
    Optional<Transaction> findByTransactionIdAndOperationAndAccountOperationCode(String referenceId, TransactionOperation operation, String accountOperationCode);

    List<Transaction> findAllByStatusAndOperator(TransactionStatus transactionStatus, Operator operator);
    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status = :status AND t.createdAt <= :timeLimit")
    List<Transaction> findPendingTransactionsOlderThanTenMinutes(@Param("status") TransactionStatus status, @Param("timeLimit") LocalDateTime timeLimit, Pageable pageable);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status = :status " +
            "AND t.transactionDate BETWEEN :startTime AND :timeLimit " +
            "ORDER BY t.transactionDate ASC")
    List<Transaction> findTransactionsWithinDateRange(@Param("status") TransactionStatus status,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("timeLimit") LocalDateTime timeLimit,
                                                      Pageable pageable);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status IN :statuses " +
            "AND t.transactionDate BETWEEN :startTime AND :timeLimit " +
            "ORDER BY t.transactionDate ASC")
    List<Transaction> findTransactionsWithinDateRange(@Param("statuses") List<TransactionStatus> statuses,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("timeLimit") LocalDateTime timeLimit,
                                                      Pageable pageable);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status IN :statuses " +
            "AND t.transactionDate BETWEEN :startTime AND :timeLimit " +
            "AND t.operator IN :operators " +
            "AND t.operation IN :operations " +
            "ORDER BY t.transactionDate ASC")
    List<Transaction> findTransactionsWithinDateRangeByOperator(@Param("statuses") List<TransactionStatus> statuses,
                                                      @Param("operators") List<Operator> operators,
                                                      @Param("operations") List<TransactionOperation> operation,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("timeLimit") LocalDateTime timeLimit,
                                                      Pageable pageable);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status IN :statuses " +
            "AND t.transactionDate BETWEEN :startTime AND :timeLimit " +
            "AND t.operation IN :operations " +
            "ORDER BY t.transactionDate ASC")
    List<Transaction> findTransactionsWithinDateRangeByOperation(@Param("statuses") List<TransactionStatus> statuses,
                                                                @Param("operations") List<TransactionOperation> operation,
                                                                @Param("startTime") LocalDateTime startTime,
                                                                @Param("timeLimit") LocalDateTime timeLimit,
                                                                Pageable pageable);

    List<Transaction> findAllByStatus(TransactionStatus transactionStatus);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status = :transactionStatus " +
            "AND t.transactionDate >= :hoursAgo " +
            "ORDER BY t.transactionDate DESC")
    List<Transaction> findAllByStatus(@Param("transactionStatus") TransactionStatus transactionStatus,
                                      @Param("hoursAgo") LocalDateTime hoursAgo,
                                      Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.status = :status AND t.checked = :checked AND t.merchantFinalTransaction = false ORDER BY t.transactionDate ASC")
    List<Transaction> findByStatusAndCheckedSorted(
            @Param("status") TransactionStatus status,
            @Param("checked") boolean checked,
            Pageable pageable
    );

    @Query("SELECT t.accountOperation, t.operation, SUM(t.amountReversed) " +
            "FROM Transaction t " +
            "WHERE t.checked = false " +
            "AND t.status = 'SUCCESS' AND t.merchantFinalTransaction = false " +
            "GROUP BY t.accountOperation, t.operation")
    List<Object[]> findGroupedTransactions(Pageable pageable);


    List<Transaction> findAllByAccountOperationAndStatus(AccountOperation accountOperation, TransactionStatus transactionStatus);
    List<Transaction> findAllByAccountOperationAndStatusAndOperation(AccountOperation accountOperation, TransactionStatus transactionStatus, TransactionOperation operation);
    List<Transaction> findAllByAccountOperationAndStatusAndOperationAndCheckedAndMerchantFinalTransactionFalse(AccountOperation accountOperation, TransactionStatus transactionStatus, TransactionOperation operation, boolean isChecked);
    @Query("SELECT COALESCE(SUM(t.amountReversed), 0) FROM Transaction t WHERE t.accountOperation = :accountOperation AND t.status != 'FAILED' AND t.checked = false AND t.operation = 'GIVE_CHANGE' AND t.merchantFinalTransaction = false ")
    Double sumUnchecked(@Param("accountOperation") AccountOperation accountOperation);

    Optional<Transaction> findByPurchaseReference(String purchaseReference);

    Optional<Transaction> findByVoucherReference(String voucherCode);

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.transactionId = :transactionId " +
            "AND t.accountOperation.merchant.id = :merchantId " +
            "AND t.operation = :operation")
    Optional<Transaction> findByTransactionIdAndMerchantAndOperation(
            @Param("transactionId") String transactionId,
            @Param("merchantId") Long merchantId,
            @Param("operation") TransactionOperation operation
    );
}
