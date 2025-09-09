package pro.bakoai.apipvittransaction.services.psig;

import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PsigPurgeService {

    private final EntityManager em;

    /**
     * Purge la table psig_process après traitement quotidien.
     * Utilise TRUNCATE pour plus d’efficacité.
     *
     * @return nombre de lignes supprimées (selon la DB, TRUNCATE peut retourner 0)
     */
    @Transactional
    public int purgeAll() {
        int count = em.createNativeQuery("TRUNCATE TABLE psig_process RESTART IDENTITY").executeUpdate();
        return count;
    }
}
