package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.GimacException;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Operator;
import pro.bakoai.apipvittransaction.entities.QrTransaction;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.dtos.GimacRequestUpdate;
import pro.bakoai.apipvittransaction.entities.request.MerchantPurchaseUpdateRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.*;
import pro.bakoai.apipvittransaction.enums.GimacKey;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.MerchantPurchaseUpdateEvent;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.services.v2.GimacService;
import pro.bakoai.apipvittransaction.mappers.v2.GimacTransactionMapper;
import pro.bakoai.apipvittransaction.repositories.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GimacTransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountOperationRepository accountOperationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OperatorRepository operatorRepository;
    private final GimacTransactionMapper gimacTransactionMapper;
    private final ApplicationProperties applicationProperties;
    private final GimacService gimacService;
    private final ConfigPropertiesRepository configPropertiesRepository;
    private final QrTransactionRepository qrTransactionRepository;
    private final UrlService urlService;

    @PersistenceContext
    private EntityManager entityManager;


    @Value("${gimac.bakoai-participant-code}")
    private String gimacParticipantCode;


    @Transactional
    public GimacResponseCallback handleMerchantPurchase(GimacRequest merchantPurchaseRequest) {
        if (merchantPurchaseRequest.getPurchaseReference() == null || merchantPurchaseRequest.getPurchaseReference().startsWith("PAYQR")) {
            return initiateInputGimacTransaction(merchantPurchaseRequest);
        }

        Optional<Transaction> transaction = transactionRepository.findByPurchaseReference(merchantPurchaseRequest.getPurchaseReference());

        if (transaction.isEmpty()) {
            throw new GimacException("UNKNOWN_TRANSACTION", "This transaction has not been processed.");
        }

        if (!TransactionStatus.PENDING.equals(transaction.get().getStatus()) || !merchantPurchaseRequest.getState().equals("PENDING")) {
            throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected : " + transaction.get().getPurchaseReference());
        }

        boolean gimacMerchantPurchaseSyncActive = configPropertiesRepository.findByKey(GimacKey.MERCHANT_PURCHASE_SYNC_ACTIVE.name()).isEmpty() ||
                Boolean.parseBoolean(configPropertiesRepository.findByKey(GimacKey.MERCHANT_PURCHASE_SYNC_ACTIVE.name()).get().getValue());

        if (gimacMerchantPurchaseSyncActive) return handleSyncMerchantPurchase(transaction.get(), merchantPurchaseRequest.getIssuerTransactionReference(), merchantPurchaseRequest.getVoucherCode());

        int delay = configPropertiesRepository.findByKey(GimacKey.STATUS_DELAY_SECONDS.name()).isEmpty() ? 10 : Integer.parseInt(configPropertiesRepository.findByKey(GimacKey.STATUS_DELAY_SECONDS.name()).get().getValue());
        eventPublisher.publishEvent(new MerchantPurchaseUpdateEvent(
                        this,
                        transaction.get(),
                        merchantPurchaseRequest.getIssuerTransactionReference(),
                        transaction.get().getVoucherReference(),
                        transaction.get().getPurchaseReference(),
                        delay
                )
        );

        return GimacResponseCallback.builder()
                .state("PENDING")
                .acquirerTransactionRef(transaction.get().getPurchaseReference())
                .build();
    }

    private GimacResponseCallback handleSyncMerchantPurchase(Transaction transaction, String issuerTransactionReference, String voucherCode) {
        log.info("Sync merchant purchase request : {}", transaction.getPurchaseReference());
        handleSuccessMerchantPurchase(transaction, issuerTransactionReference, voucherCode);

        return GimacResponseCallback.builder()
                .state("ACCEPTED")
                .acquirerTransactionRef(transaction.getPurchaseReference())
                .build();
    }


    @Transactional
    public void updateMerchantPurchase(Transaction transaction, String issuerTransactionReference, String voucherCode, String purchaseReference) {
        log.info("Updating merchant purchase transaction reference {}", issuerTransactionReference);

        GimacStatusRequest statusRequest = GimacStatusRequest.builder()
                .asAcquirer(true)
                .reference(purchaseReference)
                .intent("merchant_purchase")
                .build();

        List<GimacStatusResponse> transactionState = gimacService.getStatus(statusRequest);

        MerchantPurchaseUpdateRequest req = MerchantPurchaseUpdateRequest.builder()
                .issuerTransactionReference(transaction.getRealOperatorTransactionId())
                .intent("merchant_purchase")
                .acquirerTransactionReference(transaction.getPurchaseReference())
                .voucherCode(voucherCode)
                .updateTime(String.valueOf(System.currentTimeMillis()))
                .build();

        if (transactionState.isEmpty()) {
            req.setState("REJECTED");
            gimacService.update(req);
        }

        if (transactionState.get(0).getStatus().equals("REJECTED") || transactionState.get(0).getStatus().equals("EXPIRED")) {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setRealOperatorTransactionId(issuerTransactionReference);
            transaction.setResponseCode(applicationProperties.getTransactionFailedCode());
            transaction.setVoucherReference(voucherCode);
            transaction.setIntent("merchant_purchase");
            transactionRepository.save(transaction);

            req.setState("REJECTED");
            gimacService.update(req);

            eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));
        }

        handleSyncMerchantPurchase(transaction, issuerTransactionReference, voucherCode);
        req.setState("ACCEPTED");
        gimacService.update(req);
    }


    public GimacResponseCallback initiateInputGimacTransaction(GimacRequest request) {
        log.info("gimac initiateInputGimacTransaction");

        if (request.getFromMember() == null) {
            log.info("gimac initiateInputGimacTransaction: from member is null");
            throw new GimacException("ISSUER NULL", "Issuer vas not specified");
        }

        if (request.getToMember().equals(gimacParticipantCode)) {
            Optional<AccountOperation> accountOperation = accountOperationRepository.findByAlias(request.getWalletDestination());

            if (accountOperation.isEmpty()) {
                log.error("Account operation not found {}", request.getWalletDestination());
                throw new GimacException("WALLET_NOT_FOUND", "This wallet is not found : " + request.getWalletDestination());
            }

            if (!accountOperation.get().getIsActive()) {
                log.error("Account operation is not active");
                throw new GimacException("WALLET_NOT_ACTIVE", "This wallet is not active : " + request.getWalletDestination());
            }

            if (!accountOperation.get().getMerchant().isActive()) {
                log.error("Merchant is not active");
                throw new GimacException("MERCHANT_NOT_ACTIVE", "This merchant is not active : " + request.getWalletDestination());
            }

            Optional<Operator> operator = operatorRepository.findByParticipantCodeAndPrimaryIsTrue(request.getFromMember());

            if (operator.isEmpty()) {
                log.error("Operator not found {}", request.getFromMember());
                throw new GimacException("OPERATOR_NOT_FOUND", "This operator is not found :" + request.getFromMember());
            }

            // TODO ajouter la vérification de l'opérateur activé sur un compte d'opération

            // TODO : verifier l'unicite d'issuerTransactionRef
            Optional<QrTransaction> qrTransaction;
            boolean qrIsDynamic = false;

            if (request.getPurchaseReference() != null) {
                qrTransaction = qrTransactionRepository.findByOperatorTransactionId(request.getPurchaseReference());
                if (qrTransaction.isPresent() && qrTransaction.get().getExpirationDate() != null) {
                    qrIsDynamic = true;

                    if (qrTransaction.get().getExpirationDate().before(Timestamp.from(Instant.now()))) {
                        log.error("qr code transaction expired");
                        throw new GimacException("TRANSACTION EXPIRED", "This transaction expired");
                    }
                }

            } else {
                qrTransaction = qrTransactionRepository.findByAccountOperationAndDynamicFalse(accountOperation.get());
            }

            if (qrTransaction.isEmpty()) {
                log.error("QR transaction not found");
                log.error("Transaction suspected");
                throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected");
            }

            String callbackUrl = urlService.getUrlValue(qrTransaction.get().getCallbackUrlCode(), accountOperation.get().getMerchant().getId());
            Transaction transaction = gimacTransactionMapper.toTransactionEvent(
                    request,
                    accountOperation.get(),
                    pro.bakoai.apipvittransaction.enums.Operator.valueOf(operator.get().getCode()),
                    qrTransaction.get().getOperation(),
                    qrTransaction.get().getCallbackUrlCode(),
                    callbackUrl
            );

            String reference = Helper.generateOperatorReference(entityManager, transaction);
            transaction.setTerminalLabel(qrTransaction.get().getTerminal().getLabel());
            transaction.setTerminalId(qrTransaction.get().getTerminalId());
            transaction.setTransactionId(qrIsDynamic ? qrTransaction.get().getReference() : request.getIssuerTransactionReference());
            transaction.setRealOperatorTransactionId(request.getIssuerTransactionReference());
            transaction.setOperatorTransactionId(qrIsDynamic ? qrTransaction.get().getOperatorTransactionId() : reference);
            transaction.setPurchaseReference(Helper.generateMillisecondRef(Const.REF_CODE));
            transaction.setVoucherReference(request.getVoucherCode());
            transaction.setIntent("merchant_purchase");
            transaction.setResponseCode(200);
            transactionRepository.save(transaction);

            boolean gimacMerchantPurchaseSyncActive = configPropertiesRepository.findByKey(GimacKey.MERCHANT_PURCHASE_SYNC_ACTIVE.name()).isEmpty() ||
                    Boolean.parseBoolean(configPropertiesRepository.findByKey(GimacKey.MERCHANT_PURCHASE_SYNC_ACTIVE.name()).get().getValue());

            if (!gimacMerchantPurchaseSyncActive) {
                int delay = configPropertiesRepository.findByKey(GimacKey.STATUS_DELAY_SECONDS.name()).isEmpty() ? 10
                        : Integer.parseInt(configPropertiesRepository.findByKey(GimacKey.STATUS_DELAY_SECONDS.name()).get().getValue());

                eventPublisher.publishEvent(new MerchantPurchaseUpdateEvent(
                                this,
                                transaction,
                                transaction.getRealOperatorTransactionId(),
                                transaction.getVoucherReference(),
                                transaction.getPurchaseReference(),
                                delay
                        )
                );

                return GimacResponseCallback.builder()
                        .state("PENDING")
                        .acquirerTransactionRef(transaction.getPurchaseReference())
                        .build();
            }

            eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));

            return GimacResponseCallback.builder()
                    .state("ACCEPTED")
                    .acquirerTransactionRef(transaction.getPurchaseReference())
                    .build();
        }

        log.error("Transaction suspected");
        throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected");
    }

    public GimacResponseCallback updatePayment(GimacRequestUpdate updateRequest) {
        log.info("gimac updatePayment {} {} {}", updateRequest.getVoucherCode(), updateRequest.getIssuerTransactionReference(), updateRequest.getAcquirerTransactionReference());

        Optional<Transaction> transaction =
                updateRequest.getIntent().equals("merchant_purchase") ?
                          transactionRepository.findByPurchaseReference(updateRequest.getPurchaseReference()) : transactionRepository.findByOperatorTransactionId(updateRequest.getIssuerTransactionReference());

        if (transaction.isEmpty()) {
            log.error("Transaction not found {}", updateRequest.getVoucherCode());
            throw new GimacException("TRANSACTION_NOT_FOUND", "This transaction is not found {}" + updateRequest.getVoucherCode());
        }


        TransactionStatus status = Helper.fromGimacUpdateStatus(updateRequest.getState());
        transaction.get().setStatus(status);
        transaction.get().setSms(updateRequest.getUpdateMessage());

        if (status.equals(TransactionStatus.SUCCESS)) {
            transaction.get().setResponseCode(applicationProperties.getTransactionSuccessCode());
        } else {
            transaction.get().setResponseCode(applicationProperties.getTransactionFailedCode());
        }

        transactionRepository.save(transaction.get());

        if (transaction.get().getMerchantResponseCode() == null && !status.equals(TransactionStatus.PENDING)) {
            eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.get().getOperatorTransactionId()));
        }

        return GimacResponseCallback.builder()
                .state(updateRequest.getState())
                .acquirerTransactionRef(transaction.get().getPurchaseReference())
                .build();
    }

    @Transactional
    public GimacKycResponse getKyc(GimacRequest kyc) {
        log.info("gimac getKyc {}", kyc.getWalletDestination());

        Optional<AccountOperation> accountOperation = accountOperationRepository.findByAlias(kyc.getWalletDestination());

        if (accountOperation.isEmpty()) {
            log.error("Account operation not found {}", kyc.getWalletDestination());
            throw new GimacException("WALLET_NOT_FOUND", "This wallet is not found :" + kyc.getWalletDestination());
        }

        Map<String, Object> data = new HashMap<>();
        data.put("firstname", accountOperation.get().getMerchant().getNickname());
        data.put("secondname", accountOperation.get().getCity().getName());

        return GimacKycResponse.builder()
                .receiverCustomerData(data)
                .state("ACCEPTED")
                .build();
    }

    private void handleSuccessMerchantPurchase(Transaction transaction, String issuerTransactionReference, String voucherCode) {
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setRealOperatorTransactionId(issuerTransactionReference);
        transaction.setResponseCode(applicationProperties.getTransactionSuccessCode());
        transaction.setVoucherReference(voucherCode);
        transaction.setIntent("merchant_purchase");
        transactionRepository.save(transaction);
        eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));
    }

}
