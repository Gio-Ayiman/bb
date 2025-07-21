package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pro.bakoai.apipvittransaction.entities.PsigProcess;

import java.time.LocalDateTime;
import java.util.List;

public interface PsigProcessRepository extends JpaRepository<PsigProcess, Long> {
    List<PsigProcess> findAllByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);
}
