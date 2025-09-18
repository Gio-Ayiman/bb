package pro.bakoai.apipvittransaction.mappers;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.RepatriationAccount;
import pro.bakoai.apipvittransaction.entities.RepatriationRequest;
import pro.bakoai.apipvittransaction.entities.RepatriationTransaction;
import pro.bakoai.apipvittransaction.enums.RepatriationMode;

import java.time.LocalDateTime;

@Component
public class RepatriationMapper {

    public RepatriationTransaction toRepatriationTransaction(
            Long repatriationRequestId,
            String status,
            String repatriationRequestReference,
            RepatriationMode repatriationMode,
            Double amount,
            String phoneNumber,
            RepatriationAccount repatriationAccount,
            Double fees,
            String repatriationReference,
            String accountOperationCode
    ){

        return RepatriationTransaction.builder()
                .transactionDate(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .repatriationRequestId(repatriationRequestId)
                .repatriationRequestReference(repatriationRequestReference)
                .repatriationMode(repatriationMode)
                .account(repatriationAccount)
                .status(status)
                .amount(amount)
                .evidence(null)
                .phoneNumber(phoneNumber)
                .fees(fees)
                .repatriationTransactionId(repatriationReference)
                .accountOperationCode(accountOperationCode)
                .build();
    }
}
