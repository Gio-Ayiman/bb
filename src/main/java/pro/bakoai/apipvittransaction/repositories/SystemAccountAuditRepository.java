package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.SystemAccountAudit;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.RepatriationMode;
import pro.bakoai.apipvittransaction.enums.RepatriationStatus;
import pro.bakoai.apipvittransaction.enums.Type;

import java.util.List;
import java.util.Optional;

@Repository
public interface SystemAccountAuditRepository extends JpaRepository<SystemAccountAudit, Long> {
    List<SystemAccountAudit> findByModeAndTypeAndStatusAndOperator(RepatriationMode mode, Type type, RepatriationStatus status, Operator operator);

    Optional<SystemAccountAudit> findByReference(String reference);
}
