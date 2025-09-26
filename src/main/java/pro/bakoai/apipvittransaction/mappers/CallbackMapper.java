package pro.bakoai.apipvittransaction.mappers;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.entities.CallbackRequest;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;

@Component
public class CallbackMapper {

    public CallbackRequest toCallBackRequest(String operatorTransactionId, AbstractTransaction transaction, String callbackMediatype) {

        int code = 0;
        if (transaction.getStatus().equals(TransactionStatus.SUCCESS)) code = 200;
        if (transaction.getStatus().equals(TransactionStatus.PENDING)) code = 100;
        if (transaction.getStatus().equals(TransactionStatus.FAILED)) code = 400;

        return CallbackRequest.builder()
                .amount(transaction.getAmount())
                .totalAmount(transaction.getFees() + transaction.getAmount())
                .customerID(transaction.getMsisdn())
                .transactionId(operatorTransactionId)
                .merchantReferenceId(transaction.getTransactionId())
                .status(transaction.getStatus().name())
                .fees(transaction.getFees())
                .chargeOwner(transaction.getCharge().name())
                .freeInfo(transaction.getFreeInfo())
                .transactionOperation(transaction.getOperation())
                .code(code)
                .url(transaction.getCallbackUrl())
                .callbackMediaType(callbackMediatype)
                .operator(transaction.getOperator())
                .build();
    }

    public CallbackRequest toCallBackRequest(AbstractTransaction transaction, String callbackMediatype) {

        /*int code = 0;
        if (transaction.getStatus().equals(TransactionStatus.SUCCESS)) code = 200;
        if (transaction.getStatus().equals(TransactionStatus.PENDING)) code = 100;
        if (transaction.getStatus().equals(TransactionStatus.FAILED)) code = 400;*/

        return CallbackRequest.builder()
                .amount(transaction.getAmount())
                .totalAmount(transaction.getFees() + transaction.getAmount())
                .customerID(transaction.getMsisdn())
                .transactionId(transaction.getOperatorTransactionId())
                .merchantReferenceId(transaction.getTransactionId())
                .status(transaction.getStatus().name())
                .fees(transaction.getFees())
                .chargeOwner(transaction.getCharge().name())
                .freeInfo(transaction.getFreeInfo())
                .transactionOperation(transaction.getOperation())
                .code(transaction.getResponseCode())
                .url(transaction.getCallbackUrl())
                .callbackMediaType(callbackMediatype)
                .operator(transaction.getOperator())
                .terminalId(transaction.getTerminalId())
                .accountOperationCode(transaction.getOperationAccount())
                .build();
    }


    public CallbackRequest toCallbackRequest(AbstractTransaction transaction, int code, String callbackMediatype) {
        return CallbackRequest.builder()
                .amount(transaction.getAmount())
                .totalAmount(transaction.getFees() + transaction.getAmount())
                .customerID(transaction.getMsisdn())
                .transactionId(transaction.getOperatorTransactionId())
                .merchantReferenceId(transaction.getTransactionId())
                .status(transaction.getStatus().name())
                .fees(transaction.getFees())
                .chargeOwner(transaction.getCharge().name())
                .freeInfo(transaction.getFreeInfo())
                .transactionOperation(transaction.getOperation())
                .code(code)
                .url(transaction.getCallbackUrl())
                .callbackMediaType(callbackMediatype)
                .operator(transaction.getOperator())
                .build();
    }
}
