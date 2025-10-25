package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pro.bakoai.apipvittransaction.config.AirtelFeeProperties;
import pro.bakoai.apipvittransaction.config.NotificationProperties;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.event.TransactionStatusChangeFromCallbackEvent;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.repositories.ConfigPropertiesRepository;
import pro.bakoai.apipvittransaction.utils.NotificationUtil;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionDispatcherService {
    private final TransactionServiceV2 transactionService;
    private final TransactionTestServiceV2 transactionTestService;
    private final TransactionWebServiceV2 transactionWebService;
    private final CommonTransactionService commonTransactionService;
    private final ApplicationProperties applicationProperties;
    private final AirtelFeeProperties airtelFeeProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final OperatorService operatorService;
    private final ConfigPropertiesRepository configPropertiesRepository;


    @PersistenceContext
    private EntityManager entityManager;

    public Object dispatchTransaction(TransactionRequest request) {
        log.info("request: {}", request);

        commonTransactionService.checkTransactionReference(request.getTransRef(), request.getTransAccountOperation(), request.getTransOperation());
        Boolean isTestAccount = commonTransactionService.isTestAccount(request.getTransAccountOperation());

        if (isTestAccount && request.getTransOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            throw new UnprocessableOperationException(ErrorEnum.TYPE_TRANSACTION_NOT_VALID);
        }

        if (isTestAccount && request.getTransService().equals(pro.bakoai.apipvittransaction.enums.Service.RESTFUL)) {
            log.info("Detected test account for operation code: {}", request.getTransAccountOperation());
            return processTestTransaction(request);
        }

        return switch (request.getTransService()) {
            case WEB, RESTLINK, VISA_MASTERCARD -> processWebTransaction(request, isTestAccount);
            case RESTFUL -> processRestTransaction(request);
        };
    }

    public Transaction initiateTransaction(TransactionRequest request) {
        AccountOperation accountOperation = commonTransactionService.getAccountOperationFromRequest(request);

        if (!request.getTransOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (request.getTransAmount() + accountOperation.getBalance() > accountOperation.getMaxBalance()) {
                log.error("### ERROR TransactionWebService.createWebTransaction() : Operation Account balance has been reached");
                throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_BALANCE_REACHED);
            }
        }

        ApiSource apiSource = request.getParticipantCode() != null ? ApiSource.GIMAC : ApiSource.PRIVATE;
        Transaction transaction = commonTransactionService.createTransactionFromRequest(request, accountOperation, apiSource);

        Double fees = Helper.calculateRoundedFees(commonTransactionService.calculateFees(transaction, accountOperation));
        Double opFees = Helper.calculateRoundedFees(commonTransactionService.calculateOperatorFees(transaction));

        Optional<ConfigProperties> newAirtelFeesCalculation = configPropertiesRepository.findByKey(ConfigKey.NEW_AIRTEL_FEES_CALCULATION.name());
        boolean isNewAirtelFeesCalculation = newAirtelFeesCalculation.filter(configProperties -> Boolean.parseBoolean(configProperties.getValue())).isPresent();
        TransactionAmounts transactionAmounts;

        if (
                isNewAirtelFeesCalculation &&
                        !request.getTransOperation().equals(TransactionOperation.GIVE_CHANGE) &&
                        !request.getTransOperation().equals(TransactionOperation.PHYSICAL_PAYMENT) &&
                        request.getTransOperator().equals(Operator.AIRTEL_MONEY)) {
            transactionAmounts = Helper.calculateAirtelAmounts(transaction, fees, airtelFeeProperties);
        } else {
            transactionAmounts = Helper.getTransactionAmount(transaction, fees, opFees);
        }

        log.info("TRANSACTION AMOUNT => {}", transactionAmounts);

        if (request.getTransService().equals(pro.bakoai.apipvittransaction.enums.Service.VISA_MASTERCARD))
            transaction.setOperator(Operator.VISA_MASTERCARD);

        String reference = Helper.generateOperatorReference(entityManager, transaction);
        transaction.setOperatorTransactionId(reference);
        transaction.setFees(fees);
        transaction.setOpFees(opFees);
        transaction.setAccountOperation(accountOperation);
        transaction.setAmountReversed(Math.abs(transactionAmounts.getAmountToReversed()));
        transaction.setAmountSentToOperator(Math.abs(transactionAmounts.getAmountSentToOperator()));

        if (request.getTransOperator().equals(Operator.AIRTEL_MONEY)) {
            if (
                    !request.getTransOperation().equals(TransactionOperation.GIVE_CHANGE) &&
                            !request.getTransOperation().equals(TransactionOperation.PHYSICAL_PAYMENT))
                transaction.setOpFees(transactionAmounts.getAirtelOpFees());
            transaction.setCpvit(transactionAmounts.getCpvit());
        }

        transaction.setMerchantFinalTransaction(Boolean.FALSE);


        Double currentAccountBalance = Helper.getCurrentAccountBalance(entityManager, accountOperation);
        Helper.checkAccountBalance(transaction, accountOperation, fees, opFees, currentAccountBalance, entityManager);
        Helper.checkActiveRepatriationAccount(accountOperation);

        Helper.checkMinAmount(transaction.getAmount(), commonTransactionService.getMinAmount(transaction.getOperator().name()));


        if (Helper.isRepatriationAccountIsMerchant(entityManager, accountOperation)) {
            log.info("PHYSICAL MERCHANT TRANSACTION");
            transaction.setType(TransactionType.C2B);
            transaction.setMerchantFinalTransaction(Boolean.TRUE);
            transaction.setChecked(Boolean.TRUE);
        }

        if ((transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT) && request.getParticipantCode() == null) || accountOperation.getCredentialsClientId() != null) {
            transaction.setMerchantFinalTransaction(Boolean.TRUE);
            transaction.setChecked(Boolean.TRUE);
        }


        return transaction;
    }


    public Object processTestTransaction(TransactionRequest request) {
        log.info("processTestTransaction");
        Transaction transaction = initiateTransaction(request);
        TransactionTest transactionTest = commonTransactionService.toTransactionTest(transaction);

        return transactionTestService.processTransaction(transactionTest);
    }

    public Object processRestTransaction(TransactionRequest request) {
        Transaction transaction = initiateTransaction(request);

        if (request.getParticipantCode() != null) {
            pro.bakoai.apipvittransaction.entities.Operator operator = operatorService.findOperatorByCode(transaction.getOperator().name());
            return transactionService.processGimacTransaction(transaction, request.getParticipantCode(), operator.getType());
        }

        switch (transaction.getOperator()) {
            case AIRTEL_MONEY -> {
                return transactionService.processAirtelTransaction(transaction);
            }
            case MOOV_MONEY -> {
                return transactionService.processMoovTransaction(transaction);
            }

            default -> throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
        }
    }

    public Object processWebTransaction(TransactionRequest request, boolean isTest) {
        Transaction transaction = initiateTransaction(request);

        Long nextSequenceValue = Helper.getSequenceNextVal(entityManager, SequenceName.TRANSACTION_URL_REF_SEQ.getValue());
        String failedRedirectionUrl = commonTransactionService.getUrlValue(transaction.getFailedRedirectionUrlCode());
        String redirectionUrl = commonTransactionService.getUrlValue(transaction.getRedirectionUrlCode());

        return transactionWebService.processWebTransaction(transaction, failedRedirectionUrl, redirectionUrl, nextSequenceValue, isTest);
    }


    public TransactionUrlResponse findByUrlKey(String urlKey) {
        return transactionWebService.findByUrlKey(urlKey);
    }

    public void triggerTransactionUrl(String urlKey) {
        transactionWebService.initiateTransactionUrl(urlKey);
    }

    public Object validateWebTransaction(String urlKey, String customerAccountNumber, String operatorCode) {
        log.info("### TransactionWebServiceV2.validateTransactionLink({})", urlKey);

        Transaction transaction = null;
        Optional<Transaction> transactionUrl = commonTransactionService.findTransactionByUrlKey(urlKey);


        if (transactionUrl.isPresent()) {
            transaction = transactionUrl.get();

            if (transaction.getExpiresAt().isBefore(LocalDateTime.now()))
                throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_EXPIRED);
            if (transaction.getIsUsed())
                throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_LINK_USED);

            return transactionWebService.validateTransactionUrl(transaction);
        }

        throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_NOT_FOUND);

    }

    public void updateTransactionOnCallbackResponse(CallbackResponse callbackResponse) {
        transactionService.updateTransactionOnCallbackResponse(callbackResponse);
    }

    public AbstractTransaction findByOperatorTransactionId(String transactionId) {


        Optional<AbstractTransaction> trans = transactionService.findByOperatorTransactionId(transactionId);
        if (trans.isPresent()) {
            return trans.get();
        }

        Optional<TransactionTest> transactionTest = transactionTestService.findByOperatorTransactionId(transactionId);

        if (transactionTest.isPresent()) {
            return transactionTest.get();
        }

        throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_NOT_FOUND);
    }

    //    @Transactional
    public AbstractTransaction updateTransactionStatus(AbstractTransaction transaction, InternalTransactionStatusDto status) {
        transaction.setVoucherReference(status.getVoucherCode());
        transaction.setStatus(status.getStatus());
        transaction.setUpdatedAt(LocalDateTime.now());
        transaction.setUpdatedBy("CALLBACK OR REFRESH STATUS");


        if (status.getMessage() != null) {
            transaction.setSms(status.getMessage());
        }

        transaction.setRealOperatorTransactionId(status.getRealReferenceId());

        if (status.getStatus().equals(TransactionStatus.SUCCESS)) {
            transaction.setResponseCode(applicationProperties.getTransactionSuccessCode());
        } else {
            transaction.setResponseCode(applicationProperties.getTransactionFailedCode());
        }

        if (transaction instanceof Transaction || transaction instanceof TransactionFinal || transaction instanceof TransactionHistory) {
            transactionService.save(transaction);
        }

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (transaction.getStatus().equals(TransactionStatus.FAILED) && status.getStatus().equals(TransactionStatus.SUCCESS)) {
                eventPublisher.publishEvent(new TransactionStatusChangeFromCallbackEvent(this, transaction, status.getStatus()));
            }
        }

        return transaction;
    }

    public boolean callbackHasAlreadySent(AbstractTransaction transaction, InternalTransactionStatusDto status) {
        log.info("#### TransactionDispatcherService.callbackHasAlreadySent");
        if (transaction.getStatus().equals(TransactionStatus.FAILED) && status.getStatus().equals(TransactionStatus.SUCCESS)) {
            AbstractTransaction transToSendCallback = updateTransactionStatus(transaction, status);

            if (transToSendCallback != null) {
                try {
                    eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));
                } catch (Exception e) {
                    log.error("Error on sending callback to merchant", e);
                }
            }

            log.info("### Callback has already sent ####");

            return true;
        }

        if (transaction.getStatus().equals(TransactionStatus.SUCCESS) && status.getStatus().equals(TransactionStatus.FAILED)) {
            log.info("### Callback has already sent ####");
            eventPublisher.publishEvent(new TransactionStatusChangeFromCallbackEvent(this, transaction, status.getStatus()));
            return true;
        }

        return false;
    }

    public NotificationDto formatMessage(AbstractTransaction transaction, TransactionStatus status, NotificationProperties notificationProperties, NotificationChannel channel) {
        log.info("### TransactionDispatcherService.formatMessage");

        String type = TransactionOperation.getReadableFrenchName(transaction.getOperation());

        Map<String, String> params = Map.of(
                "reference", transaction.getOperatorTransactionId(),
                "type", type,
                "oldStatus", transaction.getStatus().name(),
                "newStatus", status.name()
        );

        String message = NotificationUtil.formatMessage(notificationProperties.getTransactionStatusMessage(), params);

        NotificationDto notificationDto = NotificationDto.builder()
                .title(notificationProperties.getTransactionStatusTitle())
                .message(message)
                .build();

        if (NotificationChannel.EMAIL.equals(channel)) {
            notificationDto.setChannel(channel.getValue());
            notificationDto.setSender(notificationProperties.getTransactionStatusSender());
            notificationDto.setRecipients(String.join(",", notificationProperties.getTransactionStatusEmailRecipients()));
        }

        if (NotificationChannel.WHATSAPP.equals(channel)) {
            notificationDto.setChannel(channel.getValue());
            notificationDto.setRecipients(String.join(",", notificationProperties.getTransactionStatusWhatsappRecipients()));
        }

        return notificationDto;
    }

    public GimacResponseCallback handleGimacCallback(GimacRequest callback) {
        return transactionService.handleGimacCallback(callback);
    }

    public AbstractTransaction findByPurchaseReference(String purchaseReference) {
        Optional<AbstractTransaction> trans = transactionService.findByPurchaseReference(purchaseReference);
        if (trans.isPresent()) {
            return trans.get();
        }

        throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_NOT_FOUND);
    }

    public void processMerchantCallback(String transactionId) {
        transactionService.processMerchantCallback(transactionId);
    }
}
