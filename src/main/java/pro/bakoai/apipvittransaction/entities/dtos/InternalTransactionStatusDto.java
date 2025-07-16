package pro.bakoai.apipvittransaction.entities.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InternalTransactionStatusDto {
    private String transactionId;
    private String message;
    private TransactionStatus status;
    private String realReferenceId;
    private String voucherCode;
    private String purchaseReference;
    private String apiSource;
}
