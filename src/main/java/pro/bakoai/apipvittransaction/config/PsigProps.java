package pro.bakoai.apipvittransaction.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "psig")
public class PsigProps {

    private final Sftp sftp = new Sftp();
    private final Local local = new Local();
    private final Report report = new Report();
    private final Archive archive = new Archive();

    @Data
    public static class Sftp {
        private String host;
        private int port = 22;
        private String username;
        private String password;
        private String privateKey;
        private String privateKeyPass;
        private String knownHosts;
        private String remoteDir;
    }

    @Data
    public static class Local {
        private String in;
        private String tmp;
        private String archive;
    }

    @Data
    public static class Report {
        private String mailFrom;
        private List<String> mailTo = new ArrayList<>();
        private String mailSubjectPrefix = "[PSIG]";
        private boolean whatsappEnabled = false;
        private List<String> whatsappRecipients = new ArrayList<>();
        private String successLabel = "SUCCESS";
        private String failLabel = "ECHEC";
    }
    @Data
    public static class Archive {
        private int retentionDays = 90;      // garder 90 jours sur le serveur
        private String coldCopy1;            // ex: /mnt/external/psig
        private String coldCopy2;            // ex: /mnt/remote/psig   (ou montage S3/MinIO)
        private boolean enableColdCopies = true;
    }
}