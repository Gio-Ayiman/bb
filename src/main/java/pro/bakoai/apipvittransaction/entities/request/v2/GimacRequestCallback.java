package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.*;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacRequestCallback {
    private Double amount;
    private String state;
    private String issuerTransactionReference;
    private String purchaseReference;
}
