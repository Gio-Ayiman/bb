package pro.bakoai.apipvittransaction.entities.request;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class PsigRecord {

    @XmlElement(name = "TC")
    private String tc;

    @XmlElement(name = "AcquirerBusinessID")
    private String acquirerBusinessID;

    @XmlElement(name = "IssuerBusinessID")
    private String issuerBusinessID;

    @XmlElement(name = "IssuerBIN")
    private String issuerBIN;

    @XmlElement(name = "AcquirerBIN")
    private String acquirerBIN;

    @XmlElement(name = "CentralProcessingDate")
    private String centralProcessingDate;

    @XmlElement(name = "AcquirerReferenceNumber")
    private String acquirerReferenceNumber;

    @XmlElement(name = "MerchantName")
    private String merchantName;

    @XmlElement(name = "MerchantCity")
    private String merchantCity;

    @XmlElement(name = "MerchantCountryCode")
    private String merchantCountryCode;

    @XmlElement(name = "MerchantCategoryCode")
    private String merchantCategoryCode;

    @XmlElement(name = "MerchantZipOrPostalCode")
    private String merchantZipOrPostalCode;

    @XmlElement(name = "MerchantStateProvinceCode")
    private String merchantStateProvinceCode;

    @XmlElement(name = "MerchantTelephoneNumber")
    private String merchantTelephoneNumber;

    @XmlElement(name = "MerchantURL")
    private String merchantURL;

    @XmlElement(name = "MerchantEmailAddress")
    private String merchantEmailAddress;

    @XmlElement(name = "CardAcceptorID")
    private String cardAcceptorID;

    @XmlElement(name = "TerminalID")
    private String terminalID;

    @XmlElement(name = "AccountNumber")
    private String accountNumber;

    @XmlElement(name = "ExpirationDate")
    private String expirationDate;

    @XmlElement(name = "DestinationAmount")
    private String destinationAmount;

    @XmlElement(name = "DestinationCurrencyCode")
    private String destinationCurrencyCode;

    @XmlElement(name = "SourceAmount")
    private String sourceAmount;

    @XmlElement(name = "SourceCurrencyCode")
    private String sourceCurrencyCode;

    @XmlElement(name = "AuthorizationCharacteristicsIndicator")
    private String authorizationCharacteristicsIndicator;

    @XmlElement(name = "POSTerminalCapability")
    private String posTerminalCapability;

    @XmlElement(name = "CardholderIDMethod")
    private String cardholderIDMethod;

    @XmlElement(name = "POSEntryMode")
    private String posEntryMode;

    @XmlElement(name = "MOTOIndicator")
    private String motoIndicator;

    @XmlElement(name = "AuthorizationSourceCode")
    private String authorizationSourceCode;

    @XmlElement(name = "AccountSelection")
    private String accountSelection;

    @XmlElement(name = "ChipConditionCode")
    private String chipConditionCode;

    @XmlElement(name = "PurchaseDate")
    private String purchaseDate;

    @XmlElement(name = "TimeOfPurchase")
    private String timeOfPurchase;

    @XmlElement(name = "RetrievalReferenceNumber")
    private String retrievalReferenceNumber;

    @XmlElement(name = "AuthorizedAmount")
    private String authorizedAmount;

    @XmlElement(name = "AuthorizationCurrencyCode")
    private String authorizationCurrencyCode;

    @XmlElement(name = "AuthorizationCode")
    private String authorizationCode;

    @XmlElement(name = "AuthorizationResponseCode")
    private String authorizationResponseCode;

    @XmlElement(name = "ReimbursementFee")
    private String reimbursementFee;

    @XmlElement(name = "ReimbursementCurrencyCode")
    private String reimbursementCurrencyCode;

    @XmlElement(name = "InterchangeFeeAmount")
    private String interchangeFeeAmount;

    @XmlElement(name = "InterchangeCurrencyCode")
    private String interchangeCurrencyCode;

    @XmlElement(name = "SourceCurrencyExchangeRate")
    private String sourceCurrencyExchangeRate;

    @XmlElement(name = "DestinationCurrencyExchangeRate")
    private String destinationCurrencyExchangeRate;

    @XmlElement(name = "NationalTax")
    private String nationalTax;

    @XmlElement(name = "NationalTaxCurrencyCode")
    private String nationalTaxCurrencyCode;

    @XmlElement(name = "RegionalTax")
    private String regionalTax;

    @XmlElement(name = "RegionalTaxCurrencyCode")
    private String regionalTaxCurrencyCode;

    @XmlElement(name = "MerchantVATRegistrationNumber")
    private String merchantVATRegistrationNumber;

    @XmlElement(name = "CustomerVATRegistrationNumber")
    private String customerVATRegistrationNumber;

    @XmlElement(name = "ChipCardTransactionType")
    private String chipCardTransactionType;

    @XmlElement(name = "CardSequenceNumber")
    private String cardSequenceNumber;

    @XmlElement(name = "TerminalTransactionDate")
    private String terminalTransactionDate;

    @XmlElement(name = "TerminalCapabilityProfile")
    private String terminalCapabilityProfile;

    @XmlElement(name = "TerminalCountryCode")
    private String terminalCountryCode;

    @XmlElement(name = "TerminalSerialNumber")
    private String terminalSerialNumber;

    @XmlElement(name = "UnpredictableNumber")
    private String unpredictableNumber;

    @XmlElement(name = "ApplicationTransactionCounter")
    private String applicationTransactionCounter;

    @XmlElement(name = "ApplicationInterchangeProfile")
    private String applicationInterchangeProfile;

    @XmlElement(name = "Cryptogram")
    private String cryptogram;

    @XmlElement(name = "CryptogramVersion")
    private String cryptogramVersion;

    @XmlElement(name = "TerminalVerificationResults")
    private String terminalVerificationResults;

    @XmlElement(name = "CardCertificationResults")
    private String cardCertificationResults;

    @XmlElement(name = "CardVerificationResults")
    private String cardVerificationResults;

    @XmlElement(name = "CryptogramAmount")
    private String cryptogramAmount;

    @XmlElement(name = "IssuerScript1Results")
    private String issuerScript1Results;

    @XmlElement(name = "ChargebackReasonCode")
    private String chargebackReasonCode;

    @XmlElement(name = "MemberMessageText")
    private String memberMessageText;

    @XmlElement(name = "DocumentationIndicator")
    private String documentationIndicator;

    @XmlElement(name = "TCR")
    private String tcr;

    @XmlElement(name = "VoucherCode")
    private String voucherCode;
}
