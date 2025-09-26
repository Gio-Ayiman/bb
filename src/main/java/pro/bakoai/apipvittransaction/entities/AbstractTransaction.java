package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import pro.bakoai.apipvittransaction.enums.*;

import java.time.LocalDateTime;

@MappedSuperclass
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@SuperBuilder
@ToString
public abstract class AbstractTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    @CreationTimestamp
    @Column(name = "CREATED_AT")
    protected LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "UPDATED_AT")
    protected LocalDateTime updatedAt;

    @Column(name = "CREATED_BY")
    protected String createdBy;

    @Column(name = "UPDATED_BY")
    protected String updatedBy;

    @Column(name = "IS_DELETED")
    protected Boolean isDeleted;

    @Column(name = "AMOUNT")
    protected Double amount;

    @Column(name = "MSISDN")
    protected String msisdn;

    @Column(name = "TRANSACTION_ID")
    protected String transactionId;

    @Column(name = "OPERATOR_TRANSACTION_ID")
    protected String operatorTransactionId;

    @Column(name = "CURRENCY")
    protected String currency;

    @Column(name = "COUNTRY")
    protected String country;

    @Column(name = "AGENT")
    protected String agent;

    @Column(name = "CALLBACK_URL_CODE")
    protected String callbackUrlCode;

    @Column(name = "FAILED_REDIRECTION_URL_CODE")
    protected String failedRedirectionUrlCode;

    @Column(name = "REDIRECTION_URL_CODE")
    protected String redirectionUrlCode;

    @Column(name = "CALLBACK_URL")
    protected String callbackUrl;

    @Column(name = "FAILED_REDIRECTION_URL")
    protected String failedRedirectionUrl;

    @Column(name = "REDIRECTION_URL")
    protected String redirectionUrl;

    @Column(name = "FEES")
    protected Double fees;

    @Column(name = "OPERATOR_FEES")
    protected Double opFees;

    @Column(name = "AMOUNT_REVERSED")
    protected Double amountReversed;

    @Column(name = "AMOUNT_SENT_TO_OPERATOR")
    protected Double amountSentToOperator;

    @Column(name = "OPERATOR_OWNER_CHARGE")
    protected TransactionCharge opCharge;

    @Column(name = "FREE_INFO")
    protected String freeInfo;

    @Column(name = "OPERATION_ACCOUNT")
    protected String operationAccount;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS")
    protected TransactionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "TYPE")
    protected TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "OPERATOR")
    protected pro.bakoai.apipvittransaction.enums.Operator operator;

    @Enumerated(EnumType.STRING)
    @Column(name = "OPERATION")
    protected TransactionOperation operation;

    @Enumerated(EnumType.STRING)
    @Column(name = "CHARGE")
    protected TransactionCharge charge;

    @Enumerated(EnumType.STRING)
    @Column(name = "SERVICE")
    protected Service service;

    @Column(name = "URL_KEY")
    protected String urlKey;

    @Column(name = "EXPIRES_AT")
    protected LocalDateTime expiresAt;

    @Column(name = "IS_USED")
    protected Boolean isUsed;

    @Column(name = "IS_OPENED")
    protected Boolean isOpened;

    @Column(name = "CALLBACK_CONTENT_TYPE")
    protected String callbackContentType;

    @Column(name = "VISA_REFERENCE")
    protected String visaReference;

    @ManyToOne
    @JoinColumn(name = "ACCOUNT_OPERATION_ID", referencedColumnName = "ID")
    protected AccountOperation accountOperation;

    @Column(name = "SMS")
    protected String sms;

    @Column(name = "TRANSACTION_DATE")
    protected LocalDateTime transactionDate;

    @Column(name = "REPATRIATION_IS_DONE")
    protected Boolean repatriationIsDone;

    @Column(name = "IS_MERCHANT_FINAL_TRANSACTION")
    protected boolean merchantFinalTransaction;

    @Column(name = "RESPONSE_CODE")
    protected Integer responseCode;

    @Column(name = "MERCHANT_RESPONSE_CODE")
    protected Integer merchantResponseCode;

    @Column(name = "CHECKED")
    protected boolean checked;

    @Column(name = "COMMISSION_CHECKED")
    protected boolean commissionChecked;

    @Column(name = "REAL_OPERATOR_TRANSACTION_ID")
    protected String realOperatorTransactionId;

    @Column(name = "PVIT_COMMISSION_AIRTEL")
    protected Double cpvit;

    @Column(name = "PURCHASE_REFERENCE")
    protected String purchaseReference;

    @Column(name = "GIMAC_VOUCHER_REFERENCE")
    protected String voucherReference;

    @Column(name = "API_SOURCE")
    @Enumerated(EnumType.STRING)
    protected ApiSource apiSource;


    @Column(name = "INTENT")
    protected String intent;

    @Column(name = "TERMINAL_ID")
    protected String terminalId;

    @Column(name = "TERMINAL_LABEL")
    protected String terminalLabel;

}
