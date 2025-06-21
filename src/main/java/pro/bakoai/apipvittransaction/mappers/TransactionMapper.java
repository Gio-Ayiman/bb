package pro.bakoai.apipvittransaction.mappers;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.CollectionAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.MerchantRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacAccount;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacInstantResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacTransactionRequest;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionCharge;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.http.entities.GenericResponse;
import pro.bakoai.apipvittransaction.http.entities.TransactionVisaRequest;
import pro.bakoai.apipvittransaction.http.entities.request.TransactionMoovRequest;
import pro.bakoai.apipvittransaction.http.entities.response.TransactionMoovResponse;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class TransactionMapper {

    public Transaction createTransaction(TransactionRequest request, String createdBy, AccountOperation accountOperation) {
        if (request == null) {
            return null;
        }


        return Transaction.builder()
                .createdAt(LocalDateTime.now())
                .createdBy(createdBy)
                .updatedBy(createdBy)
                .agent(request.getTransAgent())
                .callbackUrl(request.getTransCallbackUrl())
                .callbackUrlCode(request.getTransCallbackUrlCode())
                .redirectionUrlCode(request.getTransRedirectionUrlCode())
                .failedRedirectionUrlCode(request.getTransFailedRedirectionUrlCode())
                .charge(request.getTransCharge())
                .opCharge(request.getTransOpCharge())
                .freeInfo(request.getTransFree())
                .transactionId(request.getTransRef())
                .amount(request.getTransAmount())
                .msisdn(request.getTransMsisdn())
                .currency(request.getTransCurrency())
                .operation(request.getTransOperation())
                .operationAccount(request.getTransAccountOperation())
                .operator(request.getTransOperator())
                .type(request.getTransType())
                .service(request.getTransService())
                .status(TransactionStatus.PENDING)
                .country(request.getTransCountry())
                .isDeleted(Boolean.FALSE)
                .callbackContentType(request.getTransCallbackContentType())
                .accountOperation(accountOperation)
                .transactionDate(LocalDateTime.now())
                .build();
    }

    public AbstractTransaction updateTransactionStatus(AbstractTransaction transaction, TransactionStatus status, String updatedBy) {
        if (transaction == null) {
            return null;
        }

        transaction.setStatus(status);
        transaction.setUpdatedAt(LocalDateTime.now());
        transaction.setUpdatedBy(updatedBy);

        return transaction;
    }

    public CollectionAirtelRequest toCollectionAirtelRequest(Transaction transaction, String country, Double amount) {
        if (transaction == null) {
            return null;
        }

        return CollectionAirtelRequest.builder()
                .msisdn(transaction.getMsisdn())
                .reference(transaction.getOperatorTransactionId())
                .amount(amount)
                .currency(transaction.getCurrency())
                .country(country)
                .build();
    }

    public CollectionAirtelRequest toCollectionAirtelRequest(Transaction transaction) {
        if (transaction == null) {
            return null;
        }
        String transactionId = Helper.generateTransactionIdForAirtel(transaction.getTransactionId(), transaction.getAccountOperation().getMerchant().getNickname());

        MerchantRequest merchant = null;
        Double amount = transaction.getAmountSentToOperator();

        if (transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            merchant = MerchantRequest.builder()
                    .msisdn(transaction.getAccountOperation().getPhysicalRepatriationAccount().getAccountNumber())
                    .build();

            amount = transaction.getAmount();
        }

        return CollectionAirtelRequest.builder()
                .msisdn(transaction.getMsisdn())
                .reference(transactionId)
                .amount(amount)
                .currency(transaction.getCurrency())
                .country(transaction.getCountry())
                .transactionId(transaction.getOperatorTransactionId())
                .merchant(merchant)
                .build();
    }

    public DisbursementAirtelRequest toDisbursementAirtelRequest(Transaction transaction, String country, Double amount) {
        if (transaction == null) {
            return null;
        }

        String transactionId = Helper.generateTransactionIdForAirtel(transaction.getTransactionId(), transaction.getAccountOperation().getMerchant().getNickname());

        return DisbursementAirtelRequest.builder()
                .msisdn(transaction.getMsisdn())
                .reference(transactionId)
                .amount(amount)
                .currency(transaction.getCurrency())
                .xCountry(country)
                .transactionId(transaction.getOperatorTransactionId())
                .type(transaction.getType().name())
                .build();
    }

    public DisbursementAirtelRequest toDisbursementAirtelRequest(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        return DisbursementAirtelRequest.builder()
                .msisdn(transaction.getMsisdn())
                .reference(transaction.getTransactionId())
                .amount(transaction.getAmountSentToOperator())
                .currency(transaction.getCurrency())
                .xCountry(transaction.getCountry())
                .transactionId(transaction.getOperatorTransactionId())
                .type(transaction.getType().name())
                .build();
    }

    public TransactionInstantResponse toTransactionResponse(GenericResponse response, String accountOperation, String reference, String operatorRef, Operator operator, TransactionOperation type, int code) {
        if (response == null) {
            return null;
        }

        String giveChangeMessage = null;
        String paymentMessage = null;

        if (type.equals(TransactionOperation.GIVE_CHANGE)) {
            if (response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.SUCCESS))
                giveChangeMessage = response.getStatus().getMessage();
            if (!response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.FAILED))
                giveChangeMessage = String.format(Message.GIVE_CHANGE_PAYMENT_FAILED, reference);
            if (!response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.AMBIGUOUS))
                giveChangeMessage = String.format(Message.SMS_GIVE_CHANGE_AMBIGUOUS, reference);
        }

        if (type.equals(TransactionOperation.PAYMENT)) {
            if (!response.getStatus().getIsSuccess()) {
                paymentMessage = String.format(Message.PAYMENT_FAILED, reference);
            } else {
                paymentMessage = String.format(Message.PAYMENT_PENDING, reference);
            }
        }


        TransactionStatus status = type == TransactionOperation.GIVE_CHANGE ?
                ((response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.SUCCESS) ?
                        TransactionStatus.SUCCESS :
                        TransactionStatus.FAILED))
                : ((response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.SUCCESS) ?
                TransactionStatus.PENDING :
                TransactionStatus.FAILED));

        return TransactionInstantResponse.builder()
                .code(code)
                .status(status)
                .message(type == TransactionOperation.GIVE_CHANGE ? giveChangeMessage : paymentMessage)
                .referenceId(reference)
                .internalReferenceId(operatorRef)
                .operationAccount(accountOperation)
                .operator(operator)
                .build();
    }

    public TransactionRequest toTransactionRequest(TransactionFinal transactionFinal) {
        if (transactionFinal == null) {
            return null;
        }

        return TransactionRequest.builder()
                .createdDate(transactionFinal.getCreatedAt())
                .createdBy(transactionFinal.getCreatedBy())
                .updatedBy(transactionFinal.getUpdatedBy())
                .transAmount(transactionFinal.getAmount())
                .transMsisdn(transactionFinal.getMsisdn())
                .transCurrency(transactionFinal.getCurrency())
                .transCountry(transactionFinal.getCountry())
                .transAgent(transactionFinal.getAgent())
                .transCallbackUrlCode(transactionFinal.getCallbackUrl())
                .transFailedRedirectionUrlCode(transactionFinal.getFailedRedirectionUrl())
                .transRedirectionUrlCode(transactionFinal.getRedirectionUrl())
                .transFree(transactionFinal.getFreeInfo())
                .transAccountOperation(transactionFinal.getOperationAccount())
                .transStatus(transactionFinal.getStatus())
                .transType(transactionFinal.getType())
                .transOperator(transactionFinal.getOperator())
                .transOperation(transactionFinal.getOperation())
                .transCharge(transactionFinal.getCharge())
                .build();
    }

    public TransactionRequest toTransactionRequest(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionRequest.builder()
                .createdDate(transaction.getCreatedAt())
                .createdBy(transaction.getCreatedBy())
                .updatedBy(transaction.getUpdatedBy())
                .transAmount(transaction.getAmount())
                .transMsisdn(transaction.getMsisdn())
                .transCurrency(transaction.getCurrency())
                .transCountry(transaction.getCountry())
                .transAgent(transaction.getAgent())
                .transCallbackUrlCode(transaction.getCallbackUrl())
                .transFailedRedirectionUrlCode(transaction.getFailedRedirectionUrl())
                .transRedirectionUrlCode(transaction.getRedirectionUrl())
                .transFree(transaction.getFreeInfo())
                .transAccountOperation(transaction.getOperationAccount())
                .transStatus(transaction.getStatus())
                .transType(transaction.getType())
                .transOperator(transaction.getOperator())
                .transOperation(transaction.getOperation())
                .transCharge(transaction.getCharge())
                .build();
    }

    public TransactionRequest toTransactionRequest(TransactionHistory transactionHistory) {
        if (transactionHistory == null) {
            return null;
        }

        return TransactionRequest.builder()
                .createdDate(transactionHistory.getCreatedAt())
                .createdBy(transactionHistory.getCreatedBy())
                .updatedBy(transactionHistory.getUpdatedBy())
                .transAmount(transactionHistory.getAmount())
                .transMsisdn(transactionHistory.getMsisdn())
                .transCurrency(transactionHistory.getCurrency())
                .transCountry(transactionHistory.getCountry())
                .transAgent(transactionHistory.getAgent())
                .transCallbackUrlCode(transactionHistory.getCallbackUrlCode())
                .transFailedRedirectionUrlCode(transactionHistory.getFailedRedirectionUrlCode())
                .transRedirectionUrlCode(transactionHistory.getRedirectionUrlCode())
                .transFree(transactionHistory.getFreeInfo())
                .transAccountOperation(transactionHistory.getOperationAccount())
                .transStatus(transactionHistory.getStatus())
                .transType(transactionHistory.getType())
                .transOperator(transactionHistory.getOperator())
                .transOperation(transactionHistory.getOperation())
                .transCharge(transactionHistory.getCharge())
                .build();
    }


    public TransactionFinal toTransactionFinal(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionFinal.builder()
                .id(transaction.getId())
                .createdAt(transaction.getCreatedAt())
                .createdBy(transaction.getCreatedBy())
                .updatedAt(transaction.getUpdatedAt())
                .updatedBy(transaction.getUpdatedBy())
                .isDeleted(transaction.getIsDeleted())
                .amount(transaction.getAmount())
                .msisdn(transaction.getMsisdn())
                .transactionId(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .country(transaction.getCountry())
                .agent(transaction.getAgent())
                .callbackUrl(transaction.getCallbackUrl())
                .failedRedirectionUrl(transaction.getFailedRedirectionUrl())
                .redirectionUrl(transaction.getRedirectionUrl())
                .callbackUrlCode(transaction.getCallbackUrlCode())
                .failedRedirectionUrlCode(transaction.getFailedRedirectionUrlCode())
                .redirectionUrlCode(transaction.getRedirectionUrlCode())
                .fees(transaction.getFees())
                .freeInfo(transaction.getFreeInfo())
                .operationAccount(transaction.getOperationAccount())
                .status(transaction.getStatus())
                .type(transaction.getType())
                .operator(transaction.getOperator())
                .operatorTransactionId(transaction.getOperatorTransactionId())
                .operation(transaction.getOperation())
                .charge(transaction.getCharge())
                .service(transaction.getService())
                .accountOperation(transaction.getAccountOperation())
                .opFees(transaction.getOpFees())
                .amountReversed(transaction.getAmountReversed())
                .amountSentToOperator(transaction.getAmountSentToOperator())
                .opCharge(transaction.getOpCharge())
                .visaReference(transaction.getVisaReference())
                .transactionDate(transaction.getTransactionDate())
                .merchantFinalTransaction(transaction.isMerchantFinalTransaction())
                .merchantResponseCode(transaction.getMerchantResponseCode())
                .responseCode(transaction.getResponseCode())
                .sms(transaction.getSms())
                .build();

    }

    public TransactionFinal toTransactionFinal(Optional<AbstractTransaction> transaction) {
        return transaction.map(abstractTransaction -> TransactionFinal.builder()
                .id(abstractTransaction.getId())
                .createdAt(abstractTransaction.getCreatedAt())
                .createdBy(abstractTransaction.getCreatedBy())
                .updatedAt(abstractTransaction.getUpdatedAt())
                .updatedBy(abstractTransaction.getUpdatedBy())
                .isDeleted(abstractTransaction.getIsDeleted())
                .amount(abstractTransaction.getAmount())
                .msisdn(abstractTransaction.getMsisdn())
                .transactionId(abstractTransaction.getTransactionId())
                .currency(abstractTransaction.getCurrency())
                .country(abstractTransaction.getCountry())
                .agent(abstractTransaction.getAgent())
                .callbackUrl(abstractTransaction.getCallbackUrl())
                .failedRedirectionUrl(abstractTransaction.getFailedRedirectionUrl())
                .redirectionUrl(abstractTransaction.getRedirectionUrl())
                .callbackUrlCode(abstractTransaction.getCallbackUrlCode())
                .failedRedirectionUrlCode(abstractTransaction.getFailedRedirectionUrlCode())
                .redirectionUrlCode(abstractTransaction.getRedirectionUrlCode())
                .fees(abstractTransaction.getFees())
                .freeInfo(abstractTransaction.getFreeInfo())
                .operationAccount(abstractTransaction.getOperationAccount())
                .status(transaction.get().getStatus())
                .type(abstractTransaction.getType())
                .operator(abstractTransaction.getOperator())
                .operatorTransactionId(abstractTransaction.getOperatorTransactionId())
                .operation(abstractTransaction.getOperation())
                .charge(abstractTransaction.getCharge())
                .service(abstractTransaction.getService())
                .visaReference(abstractTransaction.getVisaReference())
                .accountOperation(abstractTransaction.getAccountOperation())
                .opFees(abstractTransaction.getOpFees())
                .amountReversed(abstractTransaction.getAmountReversed())
                .amountSentToOperator(abstractTransaction.getAmountSentToOperator())
                .opCharge(abstractTransaction.getOpCharge())
                .transactionDate(abstractTransaction.getTransactionDate())
                .merchantFinalTransaction(abstractTransaction.isMerchantFinalTransaction())
                .merchantResponseCode(abstractTransaction.getMerchantResponseCode())
                .responseCode(abstractTransaction.getResponseCode())
                .build()).orElse(null);

    }

    public TransactionHistory toTransactionHistory(TransactionFinal transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionHistory.builder()
                .id(transaction.getId())
                .createdAt(transaction.getCreatedAt())
                .createdBy(transaction.getCreatedBy())
                .updatedAt(transaction.getUpdatedAt())
                .updatedBy(transaction.getUpdatedBy())
                .isDeleted(transaction.getIsDeleted())
                .amount(transaction.getAmount())
                .msisdn(transaction.getMsisdn())
                .transactionId(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .country(transaction.getCountry())
                .agent(transaction.getAgent())
                .callbackUrl(transaction.getCallbackUrl())
                .failedRedirectionUrl(transaction.getFailedRedirectionUrl())
                .redirectionUrl(transaction.getRedirectionUrl())
                .callbackUrlCode(transaction.getCallbackUrlCode())
                .failedRedirectionUrlCode(transaction.getFailedRedirectionUrlCode())
                .redirectionUrlCode(transaction.getRedirectionUrlCode())
                .fees(transaction.getFees())
                .freeInfo(transaction.getFreeInfo())
                .operationAccount(transaction.getOperationAccount())
                .status(transaction.getStatus())
                .type(transaction.getType())
                .operator(transaction.getOperator())
                .operation(transaction.getOperation())
                .charge(transaction.getCharge())
                .operatorTransactionId(transaction.getOperatorTransactionId())
                .service(transaction.getService())
                .visaReference(transaction.getVisaReference())
                .accountOperation(transaction.getAccountOperation())
                .opFees(transaction.getOpFees())
                .amountReversed(transaction.getAmountReversed())
                .amountSentToOperator(transaction.getAmountSentToOperator())
                .opCharge(transaction.getOpCharge())
                .transactionDate(transaction.getTransactionDate())
                .merchantFinalTransaction(transaction.isMerchantFinalTransaction())
                .merchantResponseCode(transaction.getMerchantResponseCode())
                .responseCode(transaction.getResponseCode())
                .build();
    }

    public TransactionMoovRequest toMoovTransactionRequest(AbstractTransaction transaction, Double amount) {

        return TransactionMoovRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .customerPhoneNumber(transaction.getMsisdn())
                .amount(amount)
                .merchantReference(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .userInformation(transaction.getFreeInfo())
                .ownerCharge(transaction.getCharge().name())
                .transactionType(transaction.getOperation())
                .build();
    }


    public TransactionMoovRequest toMoovTransactionRequest(AbstractTransaction transaction, Double amount, TransactionCharge chargeOwner) {

        return TransactionMoovRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .customerPhoneNumber(transaction.getMsisdn())
                .amount(amount)
                .merchantReference(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .userInformation(transaction.getFreeInfo())
                .ownerCharge(chargeOwner.name())
                .transactionType(transaction.getOperation())
                .build();
    }

    public TransactionMoovRequest toMoovTransactionRequest(AbstractTransaction transaction) {

        return TransactionMoovRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .customerPhoneNumber(Helper.normalizeGabonPhoneNumber(transaction.getMsisdn()))
                .amount(transaction.getAmountSentToOperator())
                .merchantReference(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .userInformation(transaction.getFreeInfo())
                .ownerCharge(transaction.getCharge().name())
                .transactionType(transaction.getOperation())
                .build();
    }

    public TransactionMoovRequest toMoovTransactionRequest(AbstractTransaction transaction, String phoneNumber) {

        return TransactionMoovRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .customerPhoneNumber(Helper.normalizeGabonPhoneNumber(transaction.getMsisdn()))
                .merchantPhoneNumber(Helper.normalizeGabonPhoneNumber(phoneNumber))
                .amount(transaction.getAmountSentToOperator())
                .merchantReference(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .userInformation(transaction.getFreeInfo())
                .ownerCharge(transaction.getCharge().name())
                .transactionType(transaction.getOperation())
                .build();
    }

    public TransactionMoovRequest toMoovTransactionRequest(AbstractTransaction transaction, Double amount, TransactionCharge chargeOwner, String merchantAccountNumber) {

        return TransactionMoovRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .customerPhoneNumber(transaction.getMsisdn())
                .merchantPhoneNumber(merchantAccountNumber)
                .amount(amount)
                .merchantReference(transaction.getTransactionId())
                .currency(transaction.getCurrency())
                .userInformation(transaction.getFreeInfo())
                .ownerCharge(chargeOwner.name())
                .transactionType(transaction.getOperation())
                .build();
    }

    public TransactionInstantResponse toTransactionResponse(TransactionMoovResponse transactionMoovResponse, Operator operator, String accountOperation, String reference, String operatorRef, String message, TransactionOperation operation, int code) {
        TransactionStatus status = (operation.equals(TransactionOperation.PAYMENT) || operation.equals(TransactionOperation.PHYSICAL_PAYMENT)) ? TransactionStatus.PENDING : TransactionStatus.valueOf(transactionMoovResponse.getStatus());

        return TransactionInstantResponse.builder()
                .code(code)
                .status(status)
                .message(message)
                .referenceId(reference)
                .operationAccount(accountOperation)
                .internalReferenceId(operatorRef)
                .operator(operator)
                .build();
    }

    public TransactionInstantResponse toTransactionResponse(GimacInstantResponse gimac, Operator operator, String accountOperation, String reference, String operatorRef, String message, TransactionOperation operation, int code) {

        return TransactionInstantResponse.builder()
                .code(code)
                .status(gimac.getStatus())
                .message(message)
                .referenceId(reference)
                .operationAccount(accountOperation)
                .internalReferenceId(operatorRef)
                .operator(operator)
                .build();
    }

    public TransactionStatusResponse toTransactionStatusResponse(AbstractTransaction transaction) {
        return TransactionStatusResponse.builder()
                .date(transaction.getCreatedAt())
                .transactionId(transaction.getTransactionId())
                .customerAccountNumber(transaction.getMsisdn())
                .amount(transaction.getAmount())
                .fees(transaction.getFees())
                .status(transaction.getStatus().name())
                .accountOperation(transaction.getOperationAccount())
                .operator(transaction.getOperator().name())
                .failedRedirectionUrl(transaction.getFailedRedirectionUrl())
                .successRedirectionUrl(transaction.getRedirectionUrl())
                .build();
    }


    private Operator switchOperator(Operator operator) {
        return switch (operator) {
            case AIRTEL_MONEY -> Operator.AIRTEL_MONEY;
            case MOOV_MONEY -> Operator.MOOV_MONEY;
            case VISA_MASTERCARD -> Operator.VISA_MASTERCARD;
            case PAYPAL -> Operator.PAYPAL;
            case UBA -> Operator.UBA;
            case UNKNOWN -> Operator.UNKNOWN;
        };
    }

    public TransactionVisaRequest toTransactionVisa(TransactionUrl transactionUrl) {
        return TransactionVisaRequest.builder()
                .firstName("BAKOAI")
                .lastName("BAKOAI")
                .email("supporttech@bakoai.pro")
                .redirectUrl(transactionUrl.getRedirectionUrl())
                .amount(transactionUrl.getAmountSentToOperator())
                .currency("XAF")
                .build();
    }

    public GimacTransactionRequest toGimacRequest(Transaction transaction, String participantCode, String identifierType, String purchaseReference) {

        GimacAccount sourceAccount = null;
        GimacAccount targetAccount = null;

        String walletSource =  null;
        String walletTarget = null;

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
            if (identifierType.equals("ACCOUNT")) {
                sourceAccount = new GimacAccount();
                sourceAccount.setIdentifier(transaction.getMsisdn());
                sourceAccount.setIdentifier(identifierType);
            } else {
                walletSource = transaction.getMsisdn();
            }

        }

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (identifierType.equals("ACCOUNT")) {
                targetAccount = new GimacAccount();
                targetAccount.setIdentifier(transaction.getMsisdn());
                targetAccount.setIdentifier(identifierType);
            } else {
                walletTarget = transaction.getMsisdn();
            }

        }

        String wallet = transaction.getOperation().equals(TransactionOperation.PAYMENT) ? walletSource : walletTarget;


        return GimacTransactionRequest.builder()
                .transactionDate(Instant.from(transaction.getTransactionDate()).toEpochMilli())
                .amount(transaction.getAmount())
                .info(transaction.getFreeInfo())
                .currency("950")
                .reference(transaction.getOperatorTransactionId())
                .purchaseReference(purchaseReference)
                .toOperator(participantCode)
                .destination(wallet)
                .sourceAccounts(sourceAccount != null ? List.of(sourceAccount) : null)
                .destinationAccounts(targetAccount != null ? List.of(targetAccount) : null)
                .expiresIn(0)
                .build();
    }
}
