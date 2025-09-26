package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Entity
@Table(name= "PHYSICAL_PAYMENT_FEE_SCHEDULES")
public class PhysicalPaymentFeeSchedule extends SuperFeeSchedule {
    @Column(name = "TYPE_TRANSACTION_ID")
    private Long typeTransactionId;

    @Column(name = "OPERATION_ACCOUNT_ID")
    private Long operationAccountId;
}


