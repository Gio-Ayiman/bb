package pro.bakoai.apipvittransaction.entities;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FeesResponseV2 {
    private Double fees;
    private Double totalAmount;
}
