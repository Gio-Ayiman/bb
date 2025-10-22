package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.TransactionHistory;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface TransactionHistoryRepository extends JpaRepository<TransactionHistory, Long> {
    Optional<TransactionHistory> findByTransactionId(String transactionId);

    Optional<TransactionHistory> findByTransactionIdAndAccountOperationMerchantIdAndOperation(String transactionId, Long merchantId, TransactionOperation operation);

    Optional<TransactionHistory> findByTransactionIdAndOperation(String referenceId, TransactionOperation operation);

    Optional<TransactionHistory> findByTransactionIdAndOperationAndAccountOperationCode(String referenceId, TransactionOperation operation, String accountOperationCode);

    @Modifying
    @Query("""
    UPDATE TransactionHistory th
    SET th.archived = true
    WHERE th.transactionDate < :limitDate
""")
    void archiveOldTransactionHistories(@Param("limitDate") LocalDateTime limitDate);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE transaction_history th
        SET archived = true
        WHERE th.id IN (
            SELECT id
            FROM transaction_history
            WHERE transaction_date < :limitDate
              AND COALESCE(archived, false) = false
            ORDER BY transaction_date ASC
            LIMIT :limitTrans
        )
        """, nativeQuery = true)
    int archiveOldTransactionHistories(@Param("limitDate") LocalDateTime limitDate,
                                       @Param("limitTrans") int limitTrans);
}
