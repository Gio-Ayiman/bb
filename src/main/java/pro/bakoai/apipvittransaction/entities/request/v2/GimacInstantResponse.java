package pro.bakoai.apipvittransaction.entities.request.v2;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacInstantResponse {
    protected String intent;

    protected Double amount;

    @JsonProperty("billingamount")
    protected Double billingAmount;

    @JsonProperty(value = "walletdestination")
    protected String walletDestination;

    @JsonProperty(value = "issuertrxref")
    protected String issuerTransactionReference;

    @JsonProperty(value = "acquirertrxref")
    protected String acquirerTransactionReference;

    @JsonProperty(value = "frommember")
    protected String fromMember;

    @JsonProperty(value = "tomember")
    protected String toMember;

    @JsonProperty(value = "vouchercode")
    protected String voucherCode;

    @JsonProperty(value = "dstaccounts")
    protected List<GimacAccount> accounts;

    @JsonProperty(value = "srcaccounts")
    protected List<GimacAccount> srcAccounts;

    protected String state;

    @JsonProperty(value = "updatetime")
    protected long updateTime;

    @JsonProperty(value = "rejectmsg")
    protected String rejectMessage;

    @JsonProperty(value = "updateMessage")
    protected String updateMessage;

    @JsonProperty("purchaseref")
    protected String purchaseReference;
}
