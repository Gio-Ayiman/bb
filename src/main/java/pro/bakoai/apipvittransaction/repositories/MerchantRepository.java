package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.Merchant;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MerchantRepository extends JpaRepository<Merchant, Long> {

    @Query(value = """
                    SELECT DISTINCT m.*
                    FROM merchant_accounts m
                    LEFT JOIN operation_accounts ao ON ao.merchant_account_id = m.id
                    LEFT JOIN (
                        SELECT account_operation_id, transaction_date FROM transaction_event
                        UNION ALL
                        SELECT account_operation_id, transaction_date FROM transaction
                        UNION ALL
                        SELECT account_operation_id, transaction_date FROM transaction_history
                    ) te ON te.account_operation_id = ao.id
                    WHERE (
                        (m.created_at <= :limitDate AND te.transaction_date >= :limitDate)
                        OR m.created_at > :limitDate
                    )
            
            """, nativeQuery = true)
    List<Merchant> findActiveMerchants(@Param("limitDate") LocalDateTime limitDate);


    @Query(value = """
                SELECT DISTINCT m.*
                FROM merchant_accounts m
                WHERE m.active = true
                  AND m.id NOT IN (
                    SELECT DISTINCT m2.id
                    FROM merchant_accounts m2
                    LEFT JOIN operation_accounts ao ON ao.merchant_account_id = m2.id
                    LEFT JOIN (
                        SELECT account_operation_id, transaction_date
                        FROM transaction_event
                        UNION ALL
                        SELECT account_operation_id, transaction_date
                        FROM transaction
                        UNION ALL
                        SELECT account_operation_id, transaction_date
                        FROM transaction_history
                        UNION ALL
                        SELECT account_operation_id, transaction_date
                        FROM transaction_test
                    ) AS te(account_operation_id, transaction_date) ON te.account_operation_id = ao.id
                    LEFT JOIN repatriation_accounts ra ON ra.merchant_account_id = m2.id
                    LEFT JOIN repatriation_transactions rt ON rt.repatriation_account_id = ra.id
                    LEFT JOIN users u ON u.current_merchant_account_id = m2.id
                    WHERE (
                        (m2.created_at <= :limitDate AND (
                            te.transaction_date >= :limitDate
                            OR rt.transaction_date >= :limitDate
                            OR u.last_login_at >= :limitDate
                        ))
                        OR m2.created_at > :limitDate
                    )
                )
            """, nativeQuery = true)
    List<Merchant> findInactiveMerchantsSince(@Param("limitDate") LocalDateTime limitDate);


    @Query("""
                SELECT DISTINCT ao.merchant
                FROM TransactionFinal t
                JOIN t.accountOperation ao
                WHERE t.transactionDate >= :limitDate
                AND ao.merchant.createdAt <= :limitDate
            """)
    List<Merchant> findMerchantsWithRecentTransaction(@Param("limitDate") LocalDateTime limitDate);

    @Query("""
                SELECT DISTINCT ao.merchant
                FROM Transaction te
                JOIN te.accountOperation ao
                WHERE te.transactionDate >= :limitDate
                AND ao.merchant.createdAt <= :limitDate
            """)
    List<Merchant> findMerchantsWithRecentTransactionEvent(@Param("limitDate") LocalDateTime limitDate);

    @Query("""
                SELECT DISTINCT ao.merchant
                FROM TransactionHistory th
                JOIN th.accountOperation ao
                WHERE th.transactionDate >= :limitDate
                AND ao.merchant.createdAt <= :limitDate
            """)
    List<Merchant> findMerchantsWithRecentTransactionHistory(@Param("limitDate") LocalDateTime limitDate);


    @Modifying
    @Query("""
                UPDATE Merchant m
                SET m.active = false
                WHERE m.id NOT IN :activeIds
            """)
    void deactivateMerchantsNotIn(@Param("activeIds") List<Long> activeMerchantIds);

    @Modifying
    @Query(value = """
                UPDATE merchant_accounts m
                SET active = false
                WHERE m.active = true
                  AND m.id NOT IN (
                    SELECT DISTINCT m2.id
                    FROM merchant_accounts m2
                    LEFT JOIN operation_accounts ao ON ao.merchant_account_id = m2.id
                    LEFT JOIN (
                        SELECT account_operation_id, transaction_date FROM transaction_event
                        UNION ALL
                        SELECT account_operation_id, transaction_date FROM transaction
                        UNION ALL
                        SELECT account_operation_id, transaction_date FROM transaction_history
                        UNION ALL
                        SELECT account_operation_id, transaction_date FROM transaction_test
                    ) AS te(account_operation_id, transaction_date) ON te.account_operation_id = ao.id
                    LEFT JOIN repatriation_accounts ra ON ra.merchant_account_id = m2.id
                    LEFT JOIN repatriation_transactions rt ON rt.repatriation_account_id = ra.id
                    LEFT JOIN users u ON u.current_merchant_account_id = m2.id
                    WHERE (
                        (m2.created_at <= :limitDate AND (
                            te.transaction_date >= :limitDate
                            OR rt.transaction_date >= :limitDate
                            OR u.last_login_at >= :limitDate
                        ))
                        OR m2.created_at > :limitDate
                    )
                )
            """, nativeQuery = true)
    void deactivateMerchantsNotActiveSince(@Param("limitDate") LocalDateTime limitDate);

    @Query(value = """
    SELECT m.*
    FROM merchant_accounts m
    WHERE m.active = true
      AND DATE(m.created_at) <= DATE(:limitDate)
      AND NOT EXISTS (
        SELECT 1
        FROM operation_accounts ao
        LEFT JOIN (
            SELECT account_operation_id, transaction_date
            FROM transaction_event
            UNION ALL
            SELECT account_operation_id, transaction_date
            FROM transaction
            UNION ALL
            SELECT account_operation_id, transaction_date
            FROM transaction_history
            UNION ALL
            SELECT account_operation_id, transaction_date
            FROM transaction_test
        ) te ON te.account_operation_id = ao.id
        WHERE ao.merchant_account_id = m.id
          AND te.transaction_date >= :limitDate
      )
      AND NOT EXISTS (
        SELECT 1
        FROM repatriation_accounts ra
        JOIN repatriation_transactions rt ON rt.repatriation_account_id = ra.id
        WHERE ra.merchant_account_id = m.id
          AND rt.transaction_date >= :limitDate
      )
      AND NOT EXISTS (
        SELECT 1
        FROM users u
        WHERE u.current_merchant_account_id = m.id
          AND u.last_login_at >= :limitDate
      )
""", nativeQuery = true)
    List<Merchant> findInactiveMerchantsExactlySince(@Param("limitDate") LocalDateTime limitDate);


}
