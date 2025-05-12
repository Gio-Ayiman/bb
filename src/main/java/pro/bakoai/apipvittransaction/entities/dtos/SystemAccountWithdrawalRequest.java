package pro.bakoai.apipvittransaction.entities.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SystemAccountWithdrawalRequest {
    private String accountCode;
    private Double amount;
}
