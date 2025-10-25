package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.exceptions.GimacException;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.core.utils.PVitEncrypterService;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.CollectionAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacInstantResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacTransactionRequest;
import pro.bakoai.apipvittransaction.enums.GimacKey;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.http.entities.CollectionResponse;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.http.entities.request.TransactionMoovRequest;
import pro.bakoai.apipvittransaction.http.entities.response.TransactionMoovResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.http.services.v2.GimacService;
import pro.bakoai.apipvittransaction.mappers.TransactionMapper;
import pro.bakoai.apipvittransaction.repositories.ConfigPropertiesRepository;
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
    private final ConfigPropertiesRepository configPropertiesRepository;
    private final PVitEncrypterService encrypterService;
    private final CallbackService callbackService;
    private final MerchantCallbackService merchantCallbackService;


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
        AccountOperation accountOperation = saved.getAccountOperation();
        TransactionMoovRequest transactionMoovRequest = transactionMapper.toMoovTransactionRequest(saved);

        if (accountOperation.getCredentialsClientId() != null && accountOperation.getCredentialsMerchantNumber() != null) {
            String thirdPartyId = encrypterService.decryptString(accountOperation.getCredentialsClientId());
            transactionMoovRequest.setThirdPartyId(thirdPartyId);
            transactionMoovRequest.setMerchantPhoneNumber(Helper.normalizeGabonPhoneNumber(accountOperation.getCredentialsMerchantNumber()));
        } else {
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

        }

        String message = getMessage(saved, response);
        return transactionMapper.toTransactionResponse(response, saved.getOperator(), saved.getOperationAccount(), saved.getTransactionId(), saved.getOperatorTransactionId(), message, saved.getOperation(), response.getCode() == 200 ? 200 : 400);

    }

    private Object giveChangeTransaction(Transaction transaction) {

        DisbursementAirtelRequest disbursementRequest = transactionMapper.toDisbursementAirtelRequest(transaction);

        AccountOperation account = transaction.getAccountOperation();
        if (account.getCredentialsClientId() != null && account.getCredentialsClientSecret() != null && account.getCredentialsPin() != null) {
            String clientId = encrypterService.decryptString(account.getCredentialsClientId());
            String clientSecret = encrypterService.decryptString(account.getCredentialsClientSecret());
            String pin = encrypterService.decryptString(account.getCredentialsPin());

            disbursementRequest.setClientId(clientId);
            disbursementRequest.setClientSecret(clientSecret);
            disbursementRequest.setPin(pin);
        }

        DisbursementResponse response = airtelService.disbursement(disbursementRequest, transaction.getCountry(), transaction.getCurrency());


        TransactionStatus status = response.getStatus().getStatus();
        transaction.setStatus(status);
        transaction.setUpdatedAt(LocalDateTime.now());
        log.info("Response message {}", response.getStatus().getMessage());

        transaction.setSms(response.getStatus().getMessage());

        Transaction updatedTransaction = transactionRepository.save(transaction);


        return transactionMapper.toTransactionResponse(response, updatedTransaction.getOperationAccount(), updatedTransaction.getTransactionId(),
                updatedTransaction.getOperatorTransactionId(), updatedTransaction.getOperator(), TransactionOperation.GIVE_CHANGE, response.getStatus().getIsSuccess() ? 200 : 400);
    }

    private Object paymentTransaction(Transaction transaction) {
        CollectionAirtelRequest collectionRequest = transactionMapper.toCollectionAirtelRequest(transaction);

        AccountOperation account = transaction.getAccountOperation();

        if (account.getCredentialsClientId() != null && account.getCredentialsClientSecret() != null) {
            String clientId = encrypterService.decryptString(account.getCredentialsClientId());
            String clientSecret = encrypterService.decryptString(account.getCredentialsClientSecret());

            collectionRequest.setClientId(clientId);
            collectionRequest.setClientSecret(clientSecret);
        }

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

    private static String getMessage(Transaction transaction, TransactionMoovResponse response) {
        String message = String.format(Message.PAYMENT_PENDING, transaction.getTransactionId());

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            message = response.getStatus().equals("SUCCESS") ? (response.getMessage() != null ? response.getMessage() : String.format(Message.GIVE_CHANGE_PAYMENT_SUCCESSFUL, transaction.getTransactionId())) :
                    String.format(Message.GIVE_CHANGE_FAILED, transaction.getTransactionId());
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

    @Transactional
    public void updateTransactionOnCallbackResponse(CallbackResponse callbackResponse) {
        log.info("updateTransactionOnCallbackResponse {}", callbackResponse);

        Optional<Transaction> transaction = transactionRepository.findByOperatorTransactionId(callbackResponse.getTransactionId());
        if (transaction.isPresent()) {
            log.info("{} founded in event", transaction.get().getOperatorTransactionId());
            transaction.get().setMerchantResponseCode(callbackResponse.getResponseCode());
            transactionRepository.save(transaction.get());
            return;
        }

        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findByOperatorTransactionId(callbackResponse.getTransactionId());
        transactionFinal.ifPresent(trans -> {
            log.info("{} founded in final", trans.getOperatorTransactionId());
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

    @Transactional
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
        String account = configPropertiesRepository.findByKey(GimacKey.ACCOUNT.name())
                .orElseThrow(() -> {
                    log.error("Gimac key {} not found", GimacKey.ACCOUNT.name());
                    return new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
                }).getValue();

        String sourceMode = configPropertiesRepository.findByKey(GimacKey.SOURCE_MODE.name())
                .orElseThrow(() -> {
                    log.error("Gimac key {} not found", GimacKey.SOURCE_MODE.name());
                    return new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
                }).getValue();

        String source = sourceMode.equals(GimacKey.WALLET.name()) ?
                configPropertiesRepository.findByKey(GimacKey.WALLET.name())
                        .orElseThrow(() -> {
                            log.error("Gimac key {} not found", GimacKey.WALLET.name());
                            return new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
                        }).getValue() :
                account;

        String purchaseRef = Helper.generateMillisecondRef(Const.REF_CODE);
        transaction.setPurchaseReference(purchaseRef);
        String intent = transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? getGimacIntent(identifierType, sourceMode) : "request_to_pay";
        transaction.setIntent(intent);
        Transaction saved = transactionRepository.save(transaction);
        int code = 200;

        GimacTransactionRequest request = transactionMapper.toGimacRequest(saved, participantCode, identifierType, purchaseRef, sourceMode, source, account);

        String uri = getGimacUri(transaction, identifierType, sourceMode);

        GimacInstantResponse response = gimacService.sendTransaction(request, uri);

        TransactionStatus status = Helper.fromGimacInstantStatus(response.getState());
        if (status.equals(TransactionStatus.FAILED) || status.equals(TransactionStatus.AMBIGUOUS)) {
            saved.setSms(response.getRejectMessage());
            code = 400;
        }

        saved.setStatus(status);
        log.info("voucher code {}", response.getVoucherCode());
        saved.setVoucherReference(response.getVoucherCode());
        transactionRepository.save(saved);

        String message = getMessage(transaction, status);

        return TransactionInstantResponse.builder()
                .code(code)
                .status(status)
                .message(message)
                .referenceId(transaction.getTransactionId())
                .internalReferenceId(transaction.getOperatorTransactionId())
                .operationAccount(transaction.getOperationAccount())
                .operator(transaction.getOperator())
                .build();

    }

    private static String getGimacUri(Transaction transaction, String identifierType, String sourceMode) {
        String uri = "/payment";

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (sourceMode.equals(GimacKey.WALLET.name()) && identifierType.equals("WALLET"))
                uri = "/transfer/wallet-to-wallet";
            if (sourceMode.equals(GimacKey.WALLET.name()) && identifierType.equals("ACCOUNT"))
                uri = "/transfer/wallet-to-account";
            if (sourceMode.equals(GimacKey.ACCOUNT.name()) && identifierType.equals("ACCOUNT"))
                uri = "/transfer/account-to-account";
            if (sourceMode.equals(GimacKey.ACCOUNT.name()) && identifierType.equals("WALLET"))
                uri = "/transfer/account-to-wallet";
        }
        return uri;
    }

    private static String getGimacIntent(String identifierType, String sourceMode) {
        if (sourceMode.equals(GimacKey.WALLET.name()) && identifierType.equals("WALLET")) return "mobile_transfer";
        if (sourceMode.equals(GimacKey.WALLET.name()) && identifierType.equals("ACCOUNT")) return "wallet_to_account";
        if (sourceMode.equals(GimacKey.ACCOUNT.name()) && identifierType.equals("ACCOUNT")) return "account_transfer";
        if (sourceMode.equals(GimacKey.ACCOUNT.name()) && identifierType.equals("WALLET")) return "account_to_wallet";

        return null;
    }

    private static String getMessage(Transaction transaction, TransactionStatus status) {
        String message = null;

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (!status.equals(TransactionStatus.PENDING)) {
                message = String.format(Message.GIVE_CHANGE_FAILED, transaction.getTransactionId());
            } else {
                message = String.format(Message.GIVE_CHANGE_PENDING, transaction.getTransactionId());
            }
        }

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
            if (!status.equals(TransactionStatus.PENDING)) {
                message = String.format(Message.PAYMENT_FAILED, transaction.getTransactionId());
            } else {
                message = String.format(Message.PAYMENT_PENDING, transaction.getTransactionId());
            }
        }
        return message;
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


    public void sendCallback(String transactionId) {
        try {
            transactionRepository.findByOperatorTransactionId(transactionId)
                    .ifPresent(tx -> {
                        CallbackResponse resp = callbackService.send(tx);
                        tx.setMerchantResponseCode(resp.getResponseCode());
                        transactionRepository.save(tx);
                    });
        } catch (Exception e) {
            log.error("Callback failed for {}: {}", transactionId, e, e);
        }
    }

    public void processMerchantCallback(String transactionId) {
        Transaction txSnapshot = transactionRepository
                .findByOperatorTransactionId(transactionId)
                .orElse(null);

        if (txSnapshot == null) return;

        CallbackResponse resp = callbackService.send(txSnapshot);

        merchantCallbackService.saveMerchantResponseCode(transactionId, resp.getResponseCode());
    }
}
