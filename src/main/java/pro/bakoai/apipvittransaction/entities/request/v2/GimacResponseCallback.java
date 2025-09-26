package pro.bakoai.apipvittransaction.entities.request.v2;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacResponseCallback {
    private String state;

    @JsonProperty("acquirertrxref")
    private String acquirerTransactionRef;
}
