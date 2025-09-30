package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.ConfigProperties;

import java.util.Optional;

@Repository
public interface ConfigPropertiesRepository extends JpaRepository<ConfigProperties, Long> {
    Optional<ConfigProperties> findByKey(String key);
}
