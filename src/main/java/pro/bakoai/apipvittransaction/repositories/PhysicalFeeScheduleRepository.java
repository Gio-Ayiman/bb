package pro.bakoai.apipvittransaction.repositories;

import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.PhysicalPaymentFeeSchedule;

import java.util.List;

@Repository
public interface PhysicalFeeScheduleRepository extends SuperFeeScheduleRepository<PhysicalPaymentFeeSchedule> {
    List<PhysicalPaymentFeeSchedule> findAllByOperatorCodeAndTypeTransactionCodeAndOperationAccountId(String operatorCode, String typeTransactionCode, Long operationAccountId);

}
