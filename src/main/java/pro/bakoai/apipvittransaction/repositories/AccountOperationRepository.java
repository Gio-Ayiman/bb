package pro.bakoai.apipvittransaction.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.AccountOperation;

import java.util.Optional;

@Repository
public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    Optional<AccountOperation> findByCode(String code);

    Optional<AccountOperation> findByRepatriationAccount_Id(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountOperation a WHERE a.id = :id")
    AccountOperation findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountOperation a WHERE a.code = :code")
    AccountOperation findByCodeWithLock(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountOperation> findByAlias(String alias);
}
