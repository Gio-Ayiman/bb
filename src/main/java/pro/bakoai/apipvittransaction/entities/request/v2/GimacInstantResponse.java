package pro.bakoai.apipvittransaction.entities.request.v2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacInstantResponse {
    private TransactionStatus status;
}
