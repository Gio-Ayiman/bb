package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @Setter
public class PsigFileHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "FILENAME")
    private String filename;

    @Column(name = "FILE_DATE")
    private LocalDateTime fileDate;

    @Column(name = "DOWNLOADED_AT")
    private LocalDateTime downloadedAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "PROCESSING_STATUS")
    private ProcessingStatus processingStatus = ProcessingStatus.PENDING;

    public PsigFileHistory(String filename, LocalDateTime fileDate) {
        this.filename = filename;
        this.fileDate = fileDate;
    }

    public enum ProcessingStatus {
        PENDING, DONE, FAILED
    }
}
