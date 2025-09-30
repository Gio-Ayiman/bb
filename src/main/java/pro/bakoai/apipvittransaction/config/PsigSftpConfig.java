package pro.bakoai.apipvittransaction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;


@Configuration
@EnableIntegration
public class PsigSftpConfig {

  @Bean
  public DefaultSftpSessionFactory sftpSessionFactory(PsigProps props) {
    DefaultSftpSessionFactory f = new DefaultSftpSessionFactory(true);
    f.setHost(props.getSftp().getHost());
    f.setPort(props.getSftp().getPort());
    f.setUser(props.getSftp().getUsername());
    if (props.getSftp().getPassword() != null && !props.getSftp().getPassword().isBlank()) {
      f.setPassword(props.getSftp().getPassword());
    } else {
      f.setPrivateKey(new ClassPathResource(props.getSftp().getPrivateKey()));
      if (props.getSftp().getPrivateKeyPass() != null) {
        f.setPrivateKeyPassphrase(props.getSftp().getPrivateKeyPass());
      }
    }
    f.setAllowUnknownKeys(true);
    return f;
  }
}
