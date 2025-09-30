package pro.bakoai.apipvittransaction.entities.request.v2;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class KycRequest {
    private Long transactionDate;
    private String wallet;
    private List<GimacAccount> accounts;
    private String reference;

    @JsonProperty("operator")
    private String participantCode;
}
