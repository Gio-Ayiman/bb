package pro.bakoai.apipvittransaction.entities.request;

import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class CollectionAirtelRequest {
    private String msisdn;
    private String reference;
    private String currency;
    private String country;
    private Double amount;
    private String transactionId;
    private MerchantRequest merchant;
    private String clientId;
    private String clientSecret;
    private String pin;
}
