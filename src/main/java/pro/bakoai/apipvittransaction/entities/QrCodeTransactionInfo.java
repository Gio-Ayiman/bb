package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@SuperBuilder
@ToString
public class QrCodeTransactionInfo {
    @Id
    private Long id;
    private boolean dynamic;
    private String content;
}
