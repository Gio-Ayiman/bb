package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.services.PsigIngestService;
import java.util.List;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Slf4j
@Component
@RequiredArgsConstructor
public class PsigDailyJob {

    private final PsigIngestService ingestService;
    private final PsigReconcileService reconcileService;
    private final PsigEndOfDayOrchestrator orchestrator;

    @Value("${gimac.bakoai-participant-code}")
    private final String participantCode;

    public void hourlyJob() {
        try {
            int inserted = ingestService.fetchAndIngest();
            if (inserted > 0) {
                log.info("[PSIG] Nouvelles transactions importées {} ", inserted);
            }
        } catch (Exception e) {
            log.info("ERROR lors du telechargement du fichier psig");
            log.error(e.getMessage(), e);
        }
    }

    public void endOfDayJob() {
        try {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);

            // Contrôle croisé
            PsigReconcileService.ReconcileResult result = reconcileService.reconcile(today);

            // Fichiers PSIG traités (à passer à finalizeDay pour le mail)
            List<String> psigFilenames = List.of("INCO_PSIG_"+ participantCode +"_" + today + ".XML");
            // ↳ tu peux aller chercher les vrais noms via psig_fetch_log ou ton archive locale

            // Dossier où générer les rapports
            Path reportDir = Paths.get("/data/psig/reports");

            // Appel de finalizeDay : CSV + Mail + Purge + Archivage
            orchestrator.finalizeDay(
                    psigFilenames,
                    List.of(), // fichiers locaux téléchargés (Paths) -> pour archivage
                    result.notInPVit(),
                    result.notInPsig(),
                    reportDir
            );
        } catch (Exception e) {
            log.info("ERROR lors de la reconciliation du fichier psig");
            log.error(e.getMessage(), e);
        }
    }
}
