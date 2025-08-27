package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.utils.PsigCsvExporter;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PsigEndOfDayOrchestrator {

    private final PsigCsvExporter csvExporter;
    private final PsigAlertService alertService;
        private final PsigPurgeService purgeService;
    private final PsigArchiver archiver;

    /**
     * @param psigFilenames         noms des fichiers PSIG traités (ex: INCO_PSIG_43001_20250826.XML)
     * @param processedLocalFiles   chemins locaux des fichiers téléchargés (avant archivage)
     * @param notFoundInPVit        anomalies PSIG -> PVit
     * @param notFoundInPSIG        anomalies PVit -> PSIG
     * @param reportDir             dossier où générer les CSV
     */
    public void finalizeDay(Collection<String> psigFilenames,
                            List<Path> processedLocalFiles,
                            List<String[]> notFoundInPVit,
                            List<String[]> notFoundInPSIG,
                            Path reportDir) throws Exception {

        // 1) Génération des CSV
        Path csv1 = null, csv2 = null;
        if (!notFoundInPVit.isEmpty()) {
            csv1 = csvExporter.export("NOT_FOUND_PVIT_" + today() + ".csv", notFoundInPVit, reportDir);
        }
        if (!notFoundInPSIG.isEmpty()) {
            csv2 = csvExporter.export("NOT_FOUND_PSIG_" + today() + ".csv", notFoundInPSIG, reportDir);
        }

        // 2) Déterminer le statut global
        boolean success = notFoundInPVit.isEmpty() && notFoundInPSIG.isEmpty();
        int anomalies = notFoundInPVit.size() + notFoundInPSIG.size();

        // 3) Envoyer rapport par mail et WhatsApp
        alertService.sendAll(psigFilenames, success, anomalies, csv1, csv2);

        // 4) Purger la table tampon psig_process
        purgeService.purgeAll();

        // 5) Archiver les fichiers (hot + cold copies si configurées)
        archiver.archiveAndDuplicate(processedLocalFiles);

        // 6) Nettoyage des archives anciennes (> retentionDays)
        archiver.cleanupOldArchives();
    }

    private String today() {
        return LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE); // ex: 20250826
    }
}
