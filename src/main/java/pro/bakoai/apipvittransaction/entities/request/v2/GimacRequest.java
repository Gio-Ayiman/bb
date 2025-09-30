package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.*;

import java.time.Instant;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacRequest {
    private Double amount;
    private String state;
    private String issuerTransactionReference;
    private String purchaseReference;
    private String description;
    private String voucherCode;
    private String toMember;
    private String fromMember;
    private String walletDestination;
    private String walletSource;
    private Double billingAmount;
    private Instant createTime;
    private String updateMessage;
}
