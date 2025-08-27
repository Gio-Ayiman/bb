package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.PsigProps;

import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PsigArchiver {

    private final PsigProps props;

    public List<Path> archiveAndDuplicate(List<Path> processedFiles) throws IOException {
        List<Path> targets = new ArrayList<>();
        Path hot = Paths.get(props.getLocal().getArchive());
        Files.createDirectories(hot);

        for (Path src : processedFiles) {
            Path dest = hot.resolve(src.getFileName().toString());
            Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
            targets.add(dest);

            if (props.getArchive().isEnableColdCopies()) {
                copyIfConfigured(dest, props.getArchive().getColdCopy1(), targets);
                copyIfConfigured(dest, props.getArchive().getColdCopy2(), targets);
            }
        }
        return targets;
    }

    private void copyIfConfigured(Path source, String targetDir, List<Path> targets) throws IOException {
        if (targetDir == null || targetDir.isBlank()) return;
        Path t = Paths.get(targetDir);
        Files.createDirectories(t);
        Path copy = t.resolve(source.getFileName().toString());
        Files.copy(source, copy, StandardCopyOption.REPLACE_EXISTING);
        targets.add(copy);
    }

    /** Nettoyage des archives locales > retentionDays */
    public int cleanupOldArchives() throws IOException {
        int days = props.getArchive().getRetentionDays();
        Path hot = Paths.get(props.getLocal().getArchive());
        if (!Files.isDirectory(hot)) return 0;

        int deleted = 0;
        try (var stream = Files.list(hot)) {
            for (Path p : (Iterable<Path>) stream::iterator) {
                if (Files.isRegularFile(p)) {
                    Duration age = Duration.between(
                        Files.getLastModifiedTime(p).toInstant(),
                        Instant.now()
                    );
                    if (age.toDays() > days) {
                        Files.deleteIfExists(p);
                        deleted++;
                    }
                }
            }
        }
        return deleted;
    }
}
