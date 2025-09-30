package pro.bakoai.apipvittransaction.entities.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AirtelStatusWithCredentialsRequest {
    private String transactionId;
    private String country;
    private String currency;
    private TransactionOperation operation;
    private String clientId;
    private String clientSecret;
    private String type;
}
