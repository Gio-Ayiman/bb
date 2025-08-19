package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacStatusRequest {
    private String reference;
    private Boolean asAcquirer;
    private Boolean asIssuer;
    private String voucherCode;
    private String intent;
}
