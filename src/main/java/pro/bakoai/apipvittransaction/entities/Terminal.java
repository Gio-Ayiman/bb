package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "TERMINALS")
public class Terminal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "LABEL")
    private String label;

    @Column(name = "CODE")
    private String code;

    @OneToOne
    @JoinColumn(
            name = "QR_CODE_ID", referencedColumnName = "ID"
    )
    private QrTransaction qrCode;
}
