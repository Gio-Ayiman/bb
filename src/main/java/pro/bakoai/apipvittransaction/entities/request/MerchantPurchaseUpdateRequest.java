package pro.bakoai.apipvittransaction.entities.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MerchantPurchaseUpdateRequest {
    @JsonProperty("issuertrxref")
    private String issuerTransactionReference;

    @JsonProperty("intent")
    private String intent;

    @JsonProperty("updatetime")
    private String updateTime;

    @JsonProperty("acquirertrxref")
    private String acquirerTransactionReference;

    @JsonProperty("state")
    private String state;

    @JsonProperty("vouchercode")
    private String voucherCode;
}
