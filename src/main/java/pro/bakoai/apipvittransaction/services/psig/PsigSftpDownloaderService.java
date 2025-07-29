package pro.bakoai.apipvittransaction.services.psig;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.PsigSftpProperties;
import pro.bakoai.apipvittransaction.entities.PsigFileHistory;
import pro.bakoai.apipvittransaction.repositories.PsigFileHistoryRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.Vector;

@Service
@RequiredArgsConstructor
@Slf4j
public class PsigSftpDownloaderService {

    private final PsigSftpProperties sftpProperties;
    private final PsigFileHistoryRepository fileHistoryRepository;

    @Value("${psig.participant.code}")
    private String participantCode;

    public void downloadNewFiles() {
        try {
            LocalDateTime lastDate = fileHistoryRepository.findLastDownloadedDate()
                    .orElse(LocalDateTime.MIN);

            JSch jsch = new JSch();
            Session session = jsch.getSession(
                    sftpProperties.getUsername(),
                    sftpProperties.getHost(),
                    sftpProperties.getPort()
            );
            session.setPassword(sftpProperties.getPassword());

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            session.connect();

            Channel channel = session.openChannel("sftp");
            channel.connect();
            ChannelSftp sftp = (ChannelSftp) channel;

            Vector<ChannelSftp.LsEntry> files = sftp.ls(sftpProperties.getRemoteDir());

            for (ChannelSftp.LsEntry file : files) {
                String filename = file.getFilename();
                if (filename.startsWith("INCO_PSIG_" +participantCode) && filename.endsWith(".xml")) {
                    LocalDateTime fileDate = extractDateFromFilename(filename);
                    if (fileDate.isAfter(lastDate)) {
                        String remotePath = sftpProperties.getRemoteDir() + "/" + filename;
                        String localPath = sftpProperties.getLocalDir() + filename;

                        sftp.get(remotePath, localPath);
                        fileHistoryRepository.save(new PsigFileHistory(filename, fileDate));
                        log.info("Fichier téléchargé : {}", filename);
                    }
                }
            }

            sftp.exit();
            session.disconnect();
        } catch (Exception e) {
            log.error("Erreur lors du téléchargement SFTP", e);
        }
    }

    private LocalDateTime extractDateFromFilename(String filename) {
        String[] parts = filename.split("_");
        String datetime = parts[3].replace(".xml", "");
        return LocalDateTime.parse(datetime, DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }
}
