package pro.bakoai.apipvittransaction.repositories;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pro.bakoai.apipvittransaction.entities.QrTransaction;

@Repository
public interface QrTransactionRepository extends JpaRepository<QrTransaction, Long> {
}
