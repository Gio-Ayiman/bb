package pro.bakoai.apipvittransaction.entities;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TransactionAmounts {
    private Double amountToReversed;
    private Double amountSentToOperator;
    private Double cpvit;
    private Double airtelOpFees;
}
