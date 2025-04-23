package pro.bakoai.apipvittransaction.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class PvitFeesResponse {
    private Double fees;

    @JsonProperty(value = "operator_fees")
    private Double operatorFees;
}
