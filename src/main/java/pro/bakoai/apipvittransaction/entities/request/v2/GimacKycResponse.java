package pro.bakoai.apipvittransaction.entities.request.v2;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class GimacKycResponse {
    private String state;

    @JsonProperty("receivercustomerdata")
    private Map<String, Object> receiverCustomerData;
}
