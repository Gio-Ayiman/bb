package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;

import javax.print.attribute.standard.MediaSize;
import java.sql.Timestamp;
import java.time.Instant;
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

    private Long amount;

    @CreationTimestamp
    @Column(updatable = false, name = "CREATED_AT")
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "ACCOUNT_OPERATION_ID", referencedColumnName = "ID")
    private AccountOperation accountOperation;

    @Column(name = "OPERATOR_TRANSACTION_ID")
    private String operatorTransactionId;

    @Column(name = "CALLBACK_URL_CODE")
    private String callbackUrlCode;

    @Column(name = "REFERENCE")
    private String reference;

    @Column(name = "OPERATION")
    @Enumerated(EnumType.STRING)
    private TransactionOperation operation;

    @Column(name = "TERMINAL_ID")
    private String terminalId;

    @Column(name = "IS_DYNAMIC")
    private boolean dynamic;

    @Column(name = "EXPIRATION_DATE")
    private Timestamp expirationDate;

    @OneToOne(mappedBy = "qrCode")
    private Terminal terminal;
}
