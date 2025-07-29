package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import pro.bakoai.apipvittransaction.entities.PsigProcess;

import java.time.LocalDateTime;
import java.util.List;

public interface PsigProcessRepository extends JpaRepository<PsigProcess, Long> {
    List<PsigProcess> findAllByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);

    @Modifying
    @Transactional
    @Query("DELETE FROM PsigProcess")
    void truncateTable();
}
