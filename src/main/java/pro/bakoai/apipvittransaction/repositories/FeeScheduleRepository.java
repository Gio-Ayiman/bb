package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.FeeSchedule;

import java.util.Optional;

@Repository
public interface FeeScheduleRepository extends JpaRepository<FeeSchedule, Long> {
    Optional<FeeSchedule> findByIsDefaultTrue();
}
