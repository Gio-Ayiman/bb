package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacStatusResponse {
    private String status;
    private String updateMessage;
    private String acquirerReference;
    private String voucherCode;
    private String issuerReference;
}
