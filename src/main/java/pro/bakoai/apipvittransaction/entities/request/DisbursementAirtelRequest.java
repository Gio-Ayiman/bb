package pro.bakoai.apipvittransaction.entities.request;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class DisbursementAirtelRequest {
    private String xCountry;
    private String msisdn;

    private String currency;

    private String reference;

    private String transactionId;

    private Double amount;

    private String type;
    private String clientId;
    private String clientSecret;
    private String pin;
}
