package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "PSIG_PROCESS")
public class PsigProcess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "MEMBER_BUSINESS_ID")
    private String memberBusinessId;

    @Column(name = "PROCESSING_DATE")
    private LocalDate processingDate;

    @Column(name = "ASSOCIATION")
    private String association;

    @CreationTimestamp
    @Column(updatable = false, name = "CREATED_AT")
    private LocalDateTime createdAt;

    @Column(name = "TC")
    private String tc;

    @Column(name = "ACQUIRER_BUSINESS_ID")
    private String acquirerBusinessId;

    @Column(name = "ISSUER_BUSINESS_ID")
    private String issuerBusinessId;

    @Column(name = "ISSUER_BIN")
    private String issuerBin;

    @Column(name = "ACQUIRER_BIN")
    private String acquirerBin;

    @Column(name = "CENTRAL_PROCESSING_DATE")
    private String centralProcessingDate;

    @Column(name = "ACQUIRER_REFERENCE_NUMBER")
    private String acquirerReferenceNumber;

    @Column(name = "MERCHANT_NAME")
    private String merchantName;

    @Column(name = "MERCHANT_CITY")
    private String merchantCity;

    @Column(name = "MERCHANT_COUNTRY_CODE")
    private String merchantCountryCode;

    @Column(name = "MERCHANT_CATEGORY_CODE")
    private String merchantCategoryCode;

    @Column(name = "MERCHANT_ZIP_OR_POSTAL_CODE")
    private String merchantZipOrPostalCode;

    @Column(name = "MERCHANT_STATE_PROVINCE_CODE")
    private String merchantStateProvinceCode;

    @Column(name = "MERCHANT_TELEPHONE_NUMBER")
    private String merchantTelephoneNumber;

    @Column(name = "MERCHANT_URL")
    private String merchantUrl;

    @Column(name = "MERCHANT_EMAIL_ADDRESS")
    private String merchantEmailAddress;

    @Column(name = "CARD_ACCEPTOR_ID")
    private String cardAcceptorId;

    @Column(name = "TERMINAL_ID")
    private String terminalId;

    @Column(name = "ACCOUNT_NUMBER")
    private String accountNumber;

    @Column(name = "EXPIRATION_DATE")
    private String expirationDate;

    @Column(name = "DESTINATION_AMOUNT")
    private BigDecimal destinationAmount;

    @Column(name = "DESTINATION_CURRENCY_CODE")
    private String destinationCurrencyCode;

    @Column(name = "SOURCE_AMOUNT")
    private BigDecimal sourceAmount;

    @Column(name = "SOURCE_CURRENCY_CODE")
    private String sourceCurrencyCode;

    @Column(name = "AUTHORIZATION_CHARACTERISTICS_INDICATOR")
    private String authorizationCharacteristicsIndicator;

    @Column(name = "POS_TERMINAL_CAPABILITY")
    private String posTerminalCapability;

    @Column(name = "CARDHOLDER_ID_METHOD")
    private String cardholderIdMethod;

    @Column(name = "POS_ENTRY_MODE")
    private String posEntryMode;

    @Column(name = "MOTO_INDICATOR")
    private String motoIndicator;

    @Column(name = "AUTHORIZATION_SOURCE_CODE")
    private String authorizationSourceCode;

    @Column(name = "ACCOUNT_SELECTION")
    private String accountSelection;

    @Column(name = "CHIP_CONDITION_CODE")
    private String chipConditionCode;

    @Column(name = "PURCHASE_DATE")
    private String purchaseDate;

    @Column(name = "TIME_OF_PURCHASE")
    private String timeOfPurchase;

    @Column(name = "RETRIEVAL_REFERENCE_NUMBER")
    private String retrievalReferenceNumber;

    @Column(name = "AUTHORIZED_AMOUNT")
    private BigDecimal authorizedAmount;

    @Column(name = "AUTHORIZATION_CURRENCY_CODE")
    private String authorizationCurrencyCode;

    @Column(name = "AUTHORIZATION_CODE")
    private String authorizationCode;

    @Column(name = "AUTHORIZATION_RESPONSE_CODE")
    private String authorizationResponseCode;

    @Column(name = "REIMBURSEMENT_FEE")
    private BigDecimal reimbursementFee;

    @Column(name = "REIMBURSEMENT_CURRENCY_CODE")
    private String reimbursementCurrencyCode;

    @Column(name = "INTERCHANGE_FEE_AMOUNT")
    private BigDecimal interchangeFeeAmount;

    @Column(name = "INTERCHANGE_CURRENCY_CODE")
    private String interchangeCurrencyCode;

    @Column(name = "SOURCE_CURRENCY_EXCHANGE_RATE")
    private BigDecimal sourceExchangeRate;

    @Column(name = "DESTINATION_CURRENCY_EXCHANGE_RATE")
    private BigDecimal destinationExchangeRate;

    @Column(name = "NATIONAL_TAX")
    private BigDecimal nationalTax;

    @Column(name = "NATIONAL_TAX_CURRENCY_CODE")
    private String nationalTaxCurrencyCode;

    @Column(name = "REGIONAL_TAX")
    private BigDecimal regionalTax;

    @Column(name = "REGIONAL_TAX_CURRENCY_CODE")
    private String regionalTaxCurrencyCode;

    @Column(name = "MERCHANT_VAT_REGISTRATION_NUMBER")
    private String merchantVatNumber;

    @Column(name = "CUSTOMER_VAT_REGISTRATION_NUMBER")
    private String customerVatNumber;

    @Column(name = "CHARGEBACK_REASON_CODE")
    private String chargebackReasonCode;

    @Column(name = "MEMBER_MESSAGE_TEXT", length = 2000)
    private String memberMessageText;

    @Column(name = "DOCUMENTATION_INDICATOR")
    private String documentationIndicator;

    @Column(name = "VOUCHER_CODE")
    private String voucherCode;

    @Column(name = "STATUS")
    private String psigStatus;

    @Column(name = "FILENAME")
    private String fileName;
}
