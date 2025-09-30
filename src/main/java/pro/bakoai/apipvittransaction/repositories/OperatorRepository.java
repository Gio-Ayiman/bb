package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.Operator;

import java.util.List;
import java.util.Optional;
@Repository
public interface OperatorRepository extends JpaRepository<Operator, Long> {
    Optional<Operator> findByCode(String slug);
    Optional<Operator> findByParticipantCode(String code);
    Optional<Operator> findByParticipantCodeAndPrimaryIsTrue(String code);
}
