package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.RepatriationTransaction;
import pro.bakoai.apipvittransaction.enums.RepatriationStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepatriationTransactionRepository extends JpaRepository<RepatriationTransaction, Long> {
    List<RepatriationTransaction> findByAccount_IdAndTransactionDateBetween(Long id, LocalDateTime startOfDay, LocalDateTime now);

    List<RepatriationTransaction> findByRepatriationRequestReference(String reference);

    Optional<RepatriationTransaction> findByRepatriationRequestReferenceAndStatus(String repatriationRequestReference, String name);

    List<RepatriationTransaction> findAllByStatusAndAccountOperationCode(String status, String accountOperationCode);

    List<RepatriationTransaction> findAllByStatus(String status, Pageable pageable);

    List<RepatriationTransaction> findAllByCheckedAndStatus(boolean b, String status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM RepatriationTransaction r WHERE r.accountOperationCode = :accountOperationCode AND r.status != 'FAILED' AND r.checked = false")
    Double sumUnchecked(@Param("accountOperationCode") String accountOperationCode);

    @Query("""
       select coalesce(sum(t.amount), 0)
       from RepatriationTransaction t
       where t.account.id = :accountId
         and t.status in :statuses
         and t.transactionDate >= :from
         and t.transactionDate < :to
    """)
    Double sumAmountByAccountAndStatusesBetweenDates(
            @Param("accountId") Long accountId,
            @Param("statuses") Collection<RepatriationStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
