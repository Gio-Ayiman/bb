package pro.bakoai.apipvittransaction.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "psig.sftp")
@Getter
@Setter
public class PsigSftpProperties {
    private String host;
    private int port;
    private String username;
    private String password;
    private String remoteDir;
    private String localDir;
}
