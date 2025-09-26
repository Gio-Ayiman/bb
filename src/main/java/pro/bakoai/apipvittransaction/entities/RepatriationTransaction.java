package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import pro.bakoai.apipvittransaction.enums.RepatriationMode;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
@Builder
@Table(name = "REPATRIATION_TRANSACTIONS")
public class RepatriationTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "EVIDENCE")
    private String evidence;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "TRANSACTION_DATE")
    private LocalDateTime transactionDate;

    @Column(name = "REPATRIATION_REQUEST_ID")
    private Long repatriationRequestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "REPATRIATION_MODE")
    private RepatriationMode repatriationMode;

    @Column(name = "REPATRIATION_REQUEST_REFERENCE")
    private String repatriationRequestReference;

    @Column(name = "AMOUNT")
    private Double amount;

    @Column(name = "CREATED_AT")
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @Column(name = "PHONE_NUMBER")
    private String phoneNumber;

    @ManyToOne
    @JoinColumn(name = "REPATRIATION_ACCOUNT_ID", referencedColumnName = "ID")
    private RepatriationAccount account;

    @Column(name = "FEES")
    private Double fees;

    @Column(name = "REPATRIATION_TRANSACTION_ID")
    private String repatriationTransactionId;

    @Column(name = "ACCOUNT_OPERATION_CODE")
    private String accountOperationCode;

    @Column(name = "CHECKED")
    private boolean checked;

    @Column(name = "OPERATOR_MESSAGE")
    private String operatorMessage;
}
