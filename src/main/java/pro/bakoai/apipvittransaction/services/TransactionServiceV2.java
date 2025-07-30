package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.GimacProperties;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.exceptions.GimacException;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.CollectionAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacInstantResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacTransactionRequest;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.event.UpdateBalanceEvent;
import pro.bakoai.apipvittransaction.http.entities.CollectionResponse;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.http.entities.request.TransactionMoovRequest;
import pro.bakoai.apipvittransaction.http.entities.response.TransactionMoovResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.http.services.v2.GimacService;
import pro.bakoai.apipvittransaction.mappers.TransactionMapper;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionServiceV2 {
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;
    private final AirtelService airtelService;
    private final MoovService moovService;
    private final TransactionFinalRepository transactionFinalRepository;
    private final GimacService gimacService;

    @Value("${gimac.bakoai-wallet-target}")
    private String gimacWalletDestination;


    @PersistenceContext
    private EntityManager entityManager;


    public Object processAirtelTransaction(Transaction transaction) {
        if (transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            transaction.setAmountReversed(transaction.getAmount());
        }

        Transaction saved = transactionRepository.save(transaction);

        switch (saved.getOperation()) {
            case PAYMENT, PHYSICAL_PAYMENT -> {
                return paymentTransaction(saved);
            }
            case GIVE_CHANGE -> {
                return giveChangeTransaction(saved);
            }
            default -> throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
        }

    }

    public Object processMoovTransaction(Transaction transaction) {
        Transaction saved = transactionRepository.save(transaction);
        TransactionMoovRequest transactionMoovRequest = transactionMapper.toMoovTransactionRequest(saved);
        AccountOperation accountOperation = saved.getAccountOperation();

        if (Helper.isRepatriationAccountIsMerchant(entityManager, accountOperation) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            String phoneNumber = Helper.normalizeGabonPhoneNumber(
                    transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT) ?
                            Helper.getPhoneNumberOfRepatriationAccountFromOperationAccountForPhysicalRepatriation(accountOperation) :
                            Helper.getPhoneNumberOfRepatriationAccountFromOperationAccount(accountOperation)
            );
            log.info("### MOOV MARCHAND REPATRIATION ({}, {})", phoneNumber, saved.getMsisdn());
            transactionMoovRequest = transactionMapper.toMoovTransactionRequest(saved, phoneNumber);
            saved = transactionRepository.save(saved);
        }


        transactionMoovRequest.setCurrency(Const.XAF_CURRENCY);

        TransactionMoovResponse response = moovService.createTransaction(transactionMoovRequest);

        if (saved.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            TransactionStatus status = TransactionStatus.valueOf(response.getStatus());
            saved.setStatus(status);
            saved.setUpdatedAt(LocalDateTime.now());
            saved.setSms(response.getMessage());
            saved.setRealOperatorTransactionId(response.getTransactionId());
            saved = transactionRepository.save(saved);

            /*if (saved.getStatus().equals(TransactionStatus.SUCCESS))
                publishUpdateCommissionAccountBalance(saved.getFees(), saved.getOperator(), saved.getOperation(), saved.getCurrency(), saved.getOperatorTransactionId(), Sens.CREDIT, transaction.getTransactionDate(), Type.CREDIT_COMMISSION);*/
        }

        String message = getMessage(saved, response);
        return transactionMapper.toTransactionResponse(response, saved.getOperator(), saved.getOperationAccount(), saved.getTransactionId(), saved.getOperatorTransactionId(), message, saved.getOperation(), response.getCode() == 200 ? 200 : 400);

    }

    private Object giveChangeTransaction(Transaction transaction) {

        DisbursementAirtelRequest disbursementRequest = transactionMapper.toDisbursementAirtelRequest(transaction);

        DisbursementResponse response = airtelService.disbursement(disbursementRequest, transaction.getCountry(), transaction.getCurrency());


        TransactionStatus status = response.getStatus().getStatus();
        transaction.setStatus(status);
        transaction.setUpdatedAt(LocalDateTime.now());
        log.info("Response message {}", response.getStatus().getMessage());

        transaction.setSms(response.getStatus().getMessage());

        Transaction updatedTransaction = transactionRepository.save(transaction);

        /*try {
            if (response.getStatus().getIsSuccess())
                publishUpdateCommissionAccountBalance(transaction.getFees(), transaction.getOperator(), transaction.getOperation(), transaction.getCurrency(), transaction.getOperatorTransactionId(), Sens.CREDIT, transaction.getTransactionDate(), Type.CREDIT_COMMISSION);
        } catch (Exception e) {
            log.error("Error update commission account", e);
        }*/

        return transactionMapper.toTransactionResponse(response, updatedTransaction.getOperationAccount(), updatedTransaction.getTransactionId(),
                updatedTransaction.getOperatorTransactionId(), updatedTransaction.getOperator(), TransactionOperation.GIVE_CHANGE, response.getStatus().getIsSuccess() ? 200 : 400);
    }


    private void migrateTransactionSuccess(Transaction transaction) {
        log.info("Transaction successful, moving to TransactionFinal table for ID: {}", transaction.getOperatorTransactionId());

        TransactionFinal transactionFinal = transactionMapper.toTransactionFinal(transaction);
        transactionFinalRepository.save(transactionFinal);
        transactionRepository.deleteById(transaction.getId());
    }

    private Object paymentTransaction(Transaction transaction) {
        CollectionAirtelRequest collectionRequest = transactionMapper.toCollectionAirtelRequest(transaction);
        CollectionResponse response = airtelService.collection(collectionRequest, transaction.getCountry(), transaction.getCurrency());
        int code = 200;

        if (!response.getStatus().getIsSuccess()) {
            Optional<Transaction> failedTransaction = transactionRepository.findByOperatorTransactionId(transaction.getOperatorTransactionId());
            failedTransaction.get().setStatus(response.getStatus().getStatus());
            transactionRepository.save(failedTransaction.get());
            code = 400;
        }


        return transactionMapper.toTransactionResponse(response, transaction.getOperationAccount(), transaction.getTransactionId(),
                transaction.getOperatorTransactionId(), transaction.getOperator(), TransactionOperation.PAYMENT, code);
    }

    private void publishDebitBalance(Transaction transaction) {
        eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.DEBIT, transaction.isMerchantFinalTransaction()));
    }

    private void publishCreditBalance(Transaction transaction) {
        eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.CREDIT, transaction.isMerchantFinalTransaction()));
    }

    private static String getMessage(Transaction transaction, TransactionMoovResponse response) {
        String message = String.format(Message.PAYMENT_PENDING, transaction.getTransactionId());

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            message = response.getStatus().equals("SUCCESS") ? (response.getMessage() != null ? response.getMessage() : String.format(Message.GIVE_CHANGE_PAYMENT_SUCCESSFUL, transaction.getTransactionId())) :
                    String.format(Message.GIVE_CHANGE_PAYMENT_FAILED, transaction.getTransactionId());
        }

        return message;
    }

    public void updateRepatriationDoneField(String transactionId, Boolean value) {
        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findByOperatorTransactionId(transactionId);

        if (transactionFinal.isPresent()) {
            transactionFinal.get().setRepatriationIsDone(value);
            transactionFinalRepository.save(transactionFinal.get());
        }

    }

    public DisbursementResponse proceedDisbursementAirtel(DisbursementAirtelRequest request) {
        return airtelService.disbursement(request, request.getXCountry(), request.getCurrency());
    }

    public void updateTransactionOnCallbackResponse(CallbackResponse callbackResponse) {
        log.info("updateTransactionOnCallbackResponse {}", callbackResponse);

        Optional<Transaction> transaction = transactionRepository.findByOperatorTransactionId(callbackResponse.getTransactionId());
        if (transaction.isPresent()) {
            transaction.get().setMerchantResponseCode(callbackResponse.getResponseCode());
            transactionRepository.save(transaction.get());
            return;
        }

        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findByOperatorTransactionId(callbackResponse.getTransactionId());
        transactionFinal.ifPresent(trans -> {
            trans.setMerchantResponseCode(callbackResponse.getResponseCode());
            transactionFinalRepository.save(trans);
        });

    }

    public Optional<AbstractTransaction> findByOperatorTransactionId(String transactionId) {
        log.info("findByOperatorTransactionId {}", transactionId);

        Optional<AbstractTransaction> transaction = transactionRepository.findByOperatorTransactionId(transactionId)
                .map(t -> t);

        if (transaction.isPresent()) {
            return transaction;
        }

        return transactionFinalRepository.findByOperatorTransactionId(transactionId)
                .map(t -> t);
    }

    public Optional<AbstractTransaction> findByPurchaseReference(String transactionId) {
        log.info("findByPurchaseReference {}", transactionId);

        Optional<AbstractTransaction> transaction = transactionRepository.findByPurchaseReference(transactionId)
                .map(t -> t);

        if (transaction.isPresent()) {
            return transaction;
        }

        return transactionFinalRepository.findByPurchaseReference(transactionId)
                .map(t -> t);
    }

    public AbstractTransaction save(AbstractTransaction transaction) {
        log.info("Saving transaction {}", transaction.getOperatorTransactionId());

        if (transaction instanceof TransactionFinal) {
            return transactionFinalRepository.save((TransactionFinal) transaction);
        }

        if (transaction instanceof Transaction) {
            return transactionRepository.save((Transaction) transaction);
        }

        return null;
    }

    public Object processGimacTransaction(Transaction transaction, String participantCode, String identifierType) {
        String purchaseRef = Helper.generateMillisecondRef(Const.REF_CODE);
        transaction.setPurchaseReference(purchaseRef);
        Transaction saved = transactionRepository.save(transaction);
        int code = 200;

        GimacTransactionRequest request = transactionMapper.toGimacRequest(saved, participantCode, identifierType, purchaseRef, gimacWalletDestination);
        GimacInstantResponse response = gimacService.sendTransaction(request, identifierType, saved.getOperation());

        TransactionStatus status = Helper.fromGimacInstantStatus(response.getState());
        if (status.equals(TransactionStatus.FAILED) || status.equals(TransactionStatus.AMBIGUOUS)) {
            saved.setSms(response.getRejectMessage());
            code = 400;
        }

        saved.setStatus(status);
        saved.setVoucherReference(response.getVoucherCode());
        transactionRepository.save(saved);

        String giveChangeMessage = "Message pas encore implementé";
        String paymentMessage = null;

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            /*if (response.getStatus().equals(TransactionStatus.PENDING))
                giveChangeMessage = response.getStatus().getMessage();
            if (!response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.FAILED))
                giveChangeMessage = String.format(Message.GIVE_CHANGE_PAYMENT_FAILED, reference);
            if (!response.getStatus().getIsSuccess() && response.getStatus().getStatus().equals(TransactionStatus.AMBIGUOUS))
                giveChangeMessage = String.format(Message.SMS_GIVE_CHANGE_AMBIGUOUS, reference);*/
//            TODO: A implementer
        }

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
            if (!status.equals(TransactionStatus.PENDING)) {
                paymentMessage = String.format(Message.PAYMENT_FAILED, transaction.getTransactionId());
            } else {
                paymentMessage = String.format(Message.PAYMENT_PENDING, transaction.getTransactionId());
            }
        }

        return TransactionInstantResponse.builder()
                .code(code)
                .status(status)
                .message(transaction.getOperation() == TransactionOperation.GIVE_CHANGE ? giveChangeMessage : paymentMessage)
                .referenceId(transaction.getTransactionId())
                .internalReferenceId(transaction.getOperatorTransactionId())
                .operationAccount(transaction.getOperationAccount())
                .operator(transaction.getOperator())
                .build();

    }

    public GimacResponseCallback handleGimacCallback(GimacRequest callback) {
        Optional<Transaction> transaction = transactionRepository.findByPurchaseReference(callback.getPurchaseReference());

        if (transaction.isEmpty()) {
            return GimacResponseCallback.builder()
                    .state("REJECTED")
                    .acquirerTransactionRef(null)
                    .build();
        }

        if (!TransactionStatus.PENDING.equals(transaction.get().getStatus()) || !callback.getState().equals("PENDING")) {
            throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected :" + transaction.get().getPurchaseReference());
        }

        transaction.get().setStatus(TransactionStatus.SUCCESS);
        transaction.get().setRealOperatorTransactionId(callback.getIssuerTransactionReference());
        transactionRepository.save(transaction.get());

        eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.get().getOperatorTransactionId()));

        return GimacResponseCallback.builder()
                .state("ACCEPTED")
                .acquirerTransactionRef(transaction.get().getPurchaseReference())
                .build();
    }
}
