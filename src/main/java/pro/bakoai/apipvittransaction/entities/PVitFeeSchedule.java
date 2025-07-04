package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Entity
@Table(name= "FEE_SCHEDULE_DETAILS")
public class PVitFeeSchedule extends SuperFeeSchedule {

    @Column(name = "TYPE_TRANSACTION_ID")
    private Long typeTransactionId;

    @Column(name = "OPERATION_ACCOUNT_ID")
    private Long operationAccountId;

    @ManyToOne
    @JoinColumn(name = "FEE_SCHEDULE_ID", referencedColumnName = "ID")
    private FeeSchedule feeSchedule;
}
