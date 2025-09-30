package pro.bakoai.apipvittransaction.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.QrTransaction;
import pro.bakoai.apipvittransaction.entities.Terminal;

import java.util.List;

@Repository
public interface TerminalRepository extends JpaRepository<Terminal, Long> {
    List<Terminal> findByQrCode(QrTransaction qr);
}
