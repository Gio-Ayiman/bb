package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@ToString
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "TRANSACTION")
public class TransactionFinal extends AbstractTransaction {
    @Column(name = "ARCHIVED_HISTORY")
    private boolean archivedHistory;

    @Column(name = "COMPENSATED")
    private boolean compensated;

    @Column(name = "PSIG_FILE_TRANSACTION_DATE")
    private LocalDateTime psigFileTransactionDate;

    @Column(name = "GIMAC_REPATRIATION_DONE")
    private boolean gimacRepatriationDone;
}
