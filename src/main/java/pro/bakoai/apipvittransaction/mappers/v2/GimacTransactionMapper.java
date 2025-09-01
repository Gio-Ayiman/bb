package pro.bakoai.apipvittransaction.mappers.v2;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

import java.time.LocalDateTime;

@Component
public class GimacTransactionMapper {

    public Transaction toTransactionEvent(GimacRequest request, AccountOperation accountOperation, Operator operator, TransactionOperation operation) {
        if (request == null) return null;

        return Transaction.builder()
                .createdAt(LocalDateTime.now())
                .fees(request.getBillingAmount() - request.getAmount())
                .accountOperation(accountOperation)
                .status(TransactionStatus.PENDING)
                .operation(operation)
                .amountReversed(request.getAmount())
                .transactionDate(LocalDateTime.now())
                .sms(request.getDescription())
                .amount(request.getAmount())
                .msisdn(request.getWalletDestination())
                .operator(operator)
                .voucherReference(request.getVoucherCode())
                .transactionId(request.getIssuerTransactionReference())
                .realOperatorTransactionId(request.getIssuerTransactionReference())
                .build();
    }
}
