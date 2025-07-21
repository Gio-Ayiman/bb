package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pro.bakoai.apipvittransaction.entities.PsigFileHistory;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PsigFileHistoryRepository extends JpaRepository<PsigFileHistory, Long> {
    @Query("SELECT MAX(f.fileDate) FROM PsigFileHistory f")
    Optional<LocalDateTime> findLastDownloadedDate();
}
