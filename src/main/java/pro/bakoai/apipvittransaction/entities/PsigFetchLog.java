package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "PSIG_FETCH_LOG")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PsigFetchLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "LAST_REMOTE_FILENAME")
  private String lastRemoteFilename;

  @Column(name = "LAST_REMOTE_MTIME")
  private LocalDateTime lastRemoteMtime;

  @Column(name = "UPDATED_AT")
  private LocalDateTime updatedAt;
}
