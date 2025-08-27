package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pro.bakoai.apipvittransaction.entities.PsigFetchLog;

public interface PsigFetchLogRepository extends JpaRepository<PsigFetchLog, Long> { }