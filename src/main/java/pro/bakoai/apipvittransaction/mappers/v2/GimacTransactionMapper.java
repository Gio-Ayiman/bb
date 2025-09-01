package pro.bakoai.apipvittransaction.mappers.v2;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.enums.*;

import java.time.LocalDateTime;

@Component
public class GimacTransactionMapper {

    public Transaction toTransactionEvent(GimacRequest request, AccountOperation accountOperation, Operator operator, TransactionOperation operation, String callbackUrlCode, String callbackUrl) {
        if (request == null) return null;

        return Transaction.builder()
                .createdAt(LocalDateTime.now())
                .createdBy(accountOperation.getCode())
                .updatedBy(accountOperation.getCode())
                .amountSentToOperator(request.getAmount())
                .fees(request.getBillingAmount() - request.getAmount())
                .accountOperation(accountOperation)
                .operationAccount(accountOperation.getCode())
                .callbackContentType("application/json")
                .currency("CFA")
                .country(accountOperation.getCity().getCountry().getName())
                .type(TransactionType.B2C)
                .service(Service.RESTFUL)
                .isDeleted(Boolean.FALSE)
                .apiSource(ApiSource.GIMAC)
                .status(TransactionStatus.SUCCESS)
                .operation(operation)
                .amountReversed(request.getAmount())
                .transactionDate(LocalDateTime.now())
                .sms(request.getDescription())
                .amount(request.getAmount())
                .charge(TransactionCharge.MERCHANT)
                .opCharge(TransactionCharge.MERCHANT)
                .msisdn(request.getWalletDestination())
                .operator(operator)
                .voucherReference(request.getVoucherCode())
                .transactionId(request.getIssuerTransactionReference())
                .realOperatorTransactionId(request.getIssuerTransactionReference())
                .callbackUrlCode(callbackUrlCode)
                .callbackUrl(callbackUrl)
                .callbackContentType("application/json")
                .build();
    }
}
