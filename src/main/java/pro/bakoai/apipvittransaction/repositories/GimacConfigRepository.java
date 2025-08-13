package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.GimacConfig;

import java.util.Optional;

@Repository
public interface GimacConfigRepository extends JpaRepository<GimacConfig, Long> {
    Optional<GimacConfig> findByKey(String key);
}
