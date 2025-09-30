package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GimacTransactionRequest {
    private long transactionDate;
    private String destination;
    private Double amount;
    private String info;
    private String currency;
    private String reference;
    private String transactionId;
    private String toOperator;
    private String operator;
    private String source;
    private List<GimacAccount> sourceAccounts;
    private List<GimacAccount> destinationAccounts;
    private long expiresIn;
    private String purchaseReference;
}
