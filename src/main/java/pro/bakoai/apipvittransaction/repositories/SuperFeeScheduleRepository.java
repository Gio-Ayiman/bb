package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;
import pro.bakoai.apipvittransaction.entities.SuperFeeSchedule;

import java.util.List;
@NoRepositoryBean
public interface SuperFeeScheduleRepository<T extends SuperFeeSchedule> extends JpaRepository<T, Long> {
    List<T> findAllByOperatorCode(String operatorCode);
    List<T> findAllByOperatorCodeAndTypeTransactionCode(String operatorCode, String typeTransactionCode);
//    List<T> findAllByOperatorCodeAndTypeTransactionCodeAndOperationAccountId(String operatorCode, String typeTransactionCode, Long operationAccountId);

}
