package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import org.apache.sshd.sftp.client.SftpClient;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.PsigProps;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class PsigSftpService {
  private final DefaultSftpSessionFactory factory;
  private final PsigProps props;

  public List<String> listRemote() throws IOException {
    try (var session = factory.getSession()) {
      String remoteDir = props.getSftp().getRemoteDir();

      Iterable<SftpClient.DirEntry> entries = List.of(session.list(remoteDir));

      return StreamSupport.stream(entries.spliterator(), false)
              .filter(e -> !e.getAttributes().isDirectory()) // avec Apache MINA : e.getAttributes()
              .map(SftpClient.DirEntry::getFilename)
              .sorted()
              .toList();
    }
  }

  public Path download(String remoteName) throws IOException {
    Path localDir = Paths.get(props.getLocal().getIn());
    Files.createDirectories(localDir);
    Path target = localDir.resolve(remoteName);
    try (var session = factory.getSession(); var os = Files.newOutputStream(target)) {
      session.read(props.getSftp().getRemoteDir() + "/" + remoteName, os);
    }
    return target;
  }
}
