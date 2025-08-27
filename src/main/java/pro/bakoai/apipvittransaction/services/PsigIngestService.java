package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.entities.PsigFetchLog;
import pro.bakoai.apipvittransaction.entities.PsigProcess;
import pro.bakoai.apipvittransaction.repositories.PsigFetchLogRepository;
import pro.bakoai.apipvittransaction.repositories.PsigProcessRepository;
import pro.bakoai.apipvittransaction.utils.PsigXmlParser;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PsigIngestService {
  private final PsigSftpService sftp;
  private final PsigXmlParser parser;
  private final PsigProcessRepository repo;
  private final PsigFetchLogRepository fetchLogRepo;

  @Transactional
  public int fetchAndIngest() throws Exception {
    // Lire le dernier fichier connu
    PsigFetchLog lastLog = fetchLogRepo.findAll().stream()
            .max(Comparator.comparing(PsigFetchLog::getLastRemoteMtime))
            .orElse(null);

    List<String> remoteFiles = sftp.listRemote();

    int inserted = 0;
    for (String name : remoteFiles) {
      // si déjà traité, on saute
      if (lastLog != null && name.compareTo(lastLog.getLastRemoteFilename()) <= 0) {
        continue;
      }

      // Téléchargement
      Path dl = sftp.download(name);

      // Parsing XML → objets
      List<PsigProcess> records = parser.parse(dl);

      // Sauvegarde en base (évite doublons par RRN+TC)
      for (PsigProcess p : records) {
        boolean exists = repo.findByRetrievalReferenceNumberAndTc(
                p.getRetrievalReferenceNumber(), p.getTc()
        ).isPresent();
        if (!exists) {
          repo.save(p);
          inserted++;
        }
      }

      // Mise à jour du fetch log avec ce fichier
      PsigFetchLog newLog = new PsigFetchLog();
      newLog.setLastRemoteFilename(name);
      newLog.setLastRemoteMtime(LocalDateTime.now()); // ou date réelle du fichier si dispo
      newLog.setUpdatedAt(LocalDateTime.now());
      fetchLogRepo.save(newLog);
    }
    return inserted;
  }
}
