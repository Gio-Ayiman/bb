package pro.bakoai.apipvittransaction.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.enums.Operator;

import java.util.Optional;

@Repository
public interface SystemAccountRepository extends JpaRepository<SystemAccount, Long> {
    Optional<SystemAccount> findByName(String name);

    Optional<SystemAccount> findByCode(String code);


    @Query("""
                    SELECT sa FROM SystemAccount sa
                    WHERE sa.operatorTypeTransaction.operator.code = :operatorName
                    AND sa.operatorTypeTransaction.typeTransaction.name = :transactionType
            """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SystemAccount> findByOperatorAndTypeTransaction(
            @Param("operatorName") String operatorName,
            @Param("transactionType") String transactionType
    );

    @Query("""
                    SELECT sa FROM SystemAccount sa
                    WHERE sa.operatorTypeTransaction.operator.code = :operatorName
            """)
    Optional<SystemAccount> findByOperator(String operatorName);
}
