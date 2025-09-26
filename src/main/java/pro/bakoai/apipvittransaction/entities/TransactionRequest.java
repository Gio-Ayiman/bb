package pro.bakoai.apipvittransaction.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;
import pro.bakoai.apipvittransaction.core.entities.BaseEntityIdDto;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.validators.ValidateCustomerAccountNumberRequired;
import pro.bakoai.apipvittransaction.validators.ValidateTransTypeRequired;

import java.time.LocalDateTime;


@Getter
@Setter
@ToString
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@ValidateCustomerAccountNumberRequired
//@ValidateTransTypeRequired
public class TransactionRequest extends BaseEntityIdDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime createdDate;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String createdBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String updatedBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private TransactionStatus transStatus;


    @NotNull(message = "Please provide transaction reference")
    @Schema(description = "Transaction reference", example = "REFX120239093")
    private String transRef;

    @NotNull(message = "Please provide transaction amount")
    @Schema(description = "Transaction amount", example = "1000")
    private Double transAmount;

    @Schema(description = "Transaction msisdn", example = "074****67")
    private String transMsisdn;

    @Schema(description = "Free information for transaction", example = "Toto")
    private String transFree;

    @Schema(description = "Transaction agent", example = "AGENT-001")
    private String transAgent;

    @NotNull(message = "Please provide currency")
    @Schema(description = "Transaction currency", example = "CFA")
    private String transCurrency;

    @NotNull(message = "Please provide transaction operation")
    @Schema(description = "Transaction operation", example = "PAYMENT")
    private TransactionOperation transOperation;

    @NotNull(message = "Please provide transaction charge")
    @Schema(description = "Who is support transaction fees", example = "MERCHANT")
    private TransactionCharge transCharge;

//    @NotNull(message = "Please provide transaction operator charge")
    @Schema(description = "Who is support transaction operator fees", example = "MERCHANT")
    private TransactionCharge transOpCharge;

//    @NotNull(message = "Please provide operator")
    @Schema(description = "Transaction operator", example = "AIRTEL_MONEY")
    private pro.bakoai.apipvittransaction.enums.Operator transOperator;

    @NotNull(message = "Please provide operation account")
    @Schema(description = "Operation account", example = "OP-001XL")
    private String transAccountOperation;

    @NotNull(message = "Please provide transaction country")
    @Schema(description = "Transaction country", example = "GABON")
    private String transCountry;

    @Schema(description = "Transaction callback url code", example = "XXXCODEURL")
    private String transCallbackUrlCode;

    @Schema(description = "Transaction callback url")
    private String transCallbackUrl;

    @Schema(description = "Transaction failed redirection url code", example = "XXXCODEURL")
    private String transFailedRedirectionUrlCode;

    @Schema(description = "Transaction redirection url code", example = "XXXCODEURL")
    private String transRedirectionUrlCode;

    @Schema(description = "Type of transaction", examples = {"B2C", "B2B"})
    @JsonProperty(value = "operationType")
    private TransactionType transType;

    @NotNull(message = "Please provide service")
    @Schema(description = "Transaction Service", example = "RESTFUL")
    private Service transService;

    @Schema(description = "Transaction callback content type", example = "application/json")
    private String transCallbackContentType;


    private String participantCode;

    private String identifierType;
}
