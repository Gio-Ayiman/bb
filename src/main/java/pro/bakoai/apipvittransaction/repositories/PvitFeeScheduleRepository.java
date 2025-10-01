package pro.bakoai.apipvittransaction.repositories;

import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.FeeSchedule;
import pro.bakoai.apipvittransaction.entities.PVitFeeSchedule;

import java.util.List;
@Repository
public interface PvitFeeScheduleRepository extends SuperFeeScheduleRepository<PVitFeeSchedule> {
    List<PVitFeeSchedule> findAllByFeeScheduleIdAndOperatorCodeAndTypeTransactionCode(Long id, String operator, String name);
}
