package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "QR_TRANSACTIONS")
public class QrTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double amount;

    @CreationTimestamp
    @Column(updatable = false, name = "CREATED_AT")
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "ACCOUNT_OPERATION_ID", referencedColumnName = "ID")
    private AccountOperation accountOperation;

    @Column(name = "OPERATOR_TRANSACTION_ID")
    private String operatorTransactionId;
}
