package pro.bakoai.apipvittransaction.http.entities.request;

import lombok.*;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class TransactionMoovRequest {
    private String transactionId;
    private String customerPhoneNumber;
    private String merchantPhoneNumber;
    private Double amount;
    private String merchantReference;
    private String currency;
    private String userInformation;
    private String ownerCharge;
    private TransactionOperation transactionType;
    private String thirdPartyId;
}
