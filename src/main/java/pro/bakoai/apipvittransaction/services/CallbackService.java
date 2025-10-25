package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.services.ApiMerchantService;
import pro.bakoai.apipvittransaction.mappers.CallbackMapper;
import pro.bakoai.apipvittransaction.repositories.CallbackRepository;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class CallbackService {
    private final CallbackRepository callbackRepository;
    private final CallbackMapper callbackMapper;
    private final ApiMerchantService apiMerchantService;
    private final UrlService urlService;
    private final RepatriationService repatriationService;
    private final ApplicationProperties applicationProperties;

    public void save(Callback callback) {
        log.info("### CallbackService.save({})", callback);
        callbackRepository.save(callback);
    }

    @Async
    public CompletableFuture<CallbackResponse> sendCallBack(AbstractTransaction transaction, Long merchantAccountId, String operatorReferenceId) {
        log.info("### CallbackService.sendCallBack({}, {}, {})", transaction, merchantAccountId, operatorReferenceId);

        String callbackMediaType = transaction.getCallbackContentType() == null ? MediaType.APPLICATION_JSON_VALUE : transaction.getCallbackContentType();

        CallbackRequest request = callbackMapper.toCallBackRequest(operatorReferenceId, transaction, callbackMediaType);

        log.info("### CallbackService.sendCallBack status ==> ({})", transaction.getStatus());
        if (transaction.getStatus().equals(TransactionStatus.SUCCESS) && (transaction.getOperation().equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)))
            repatriationService.autoRepatriation(transaction.getOperationAccount(), transaction.getAmountReversed(), transaction.getOperatorTransactionId(), null);

        CallbackResponse response = apiMerchantService.sendCallback(request);

        return CompletableFuture.completedFuture(response);
    }

    @Async
    public CompletableFuture<CallbackResponse> sendCallback(AbstractTransaction transaction) {
        log.info("### CallbackService.sendCallBack({})", transaction);

        String callbackMediaType = transaction.getCallbackContentType() == null ? MediaType.APPLICATION_JSON_VALUE : transaction.getCallbackContentType();

        CallbackRequest request = callbackMapper.toCallBackRequest(transaction, callbackMediaType);

        log.info("### CallbackService.sendCallBack status ==> ({})", transaction.getStatus());
        CallbackResponse response = apiMerchantService.sendCallback(request);

        return CompletableFuture.completedFuture(response);
    }

    public CallbackResponse send(AbstractTransaction transaction) {
        log.info("### CallbackService.send({})", transaction);

        String callbackMediaType = transaction.getCallbackContentType() == null ? MediaType.APPLICATION_JSON_VALUE : transaction.getCallbackContentType();
        CallbackRequest request = callbackMapper.toCallBackRequest(transaction, callbackMediaType);
        return apiMerchantService.sendCallback(request);
    }

    @Async
    public CompletableFuture<CallbackResponse> sendTestCallback(AbstractTransaction transaction) {
        log.info("### CallbackService.sendTestCallback({})", transaction);

        int code = 0;

        if (transaction instanceof TransactionTest) {
            code = ((TransactionTest) transaction).getResponseCode();
        }

        String callbackMediaType = transaction.getCallbackContentType() == null ? MediaType.APPLICATION_JSON_VALUE : transaction.getCallbackContentType();
        log.info("CallbackMediaType: {}", callbackMediaType);

        CallbackResponse response = apiMerchantService.sendCallback(callbackMapper.toCallbackRequest(transaction, code, callbackMediaType));

        return CompletableFuture.completedFuture(response);
    }

    @Async
    public CompletableFuture<CallbackResponse> sendTestCallbackV2(TransactionTest transaction) {
        String callbackMediaType = transaction.getCallbackContentType() == null ? MediaType.APPLICATION_JSON_VALUE : transaction.getCallbackContentType();
        log.info("CallbackMediaType: {}", callbackMediaType);

        CallbackResponse response = apiMerchantService.sendCallback(callbackMapper.toCallbackRequest(transaction, transaction.getResponseCode(), callbackMediaType));

        return CompletableFuture.completedFuture(response);
    }


}
