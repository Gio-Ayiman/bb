package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacMerchantPurchaseRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.event.UpdateTransactionStatusEvent;

@Service
@Slf4j
@RequiredArgsConstructor
public class CallbackHandlerService {
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionDispatcherService transactionDispatcherService;

    @Transactional
    public void handleOperatorCallback(String transactionId, TransactionStatus status, String sms, String realOperatorTransactionId) {
        log.info("Handling callback from operator for transaction: {} with status: {}", transactionId, status);

        InternalTransactionStatusDto statusDto = InternalTransactionStatusDto.builder()
                .status(status)
                .message(sms)
                .realReferenceId(realOperatorTransactionId)
                .transactionId(transactionId)
                .build();

//        eventPublisher.publishEvent(new TransactionStatusUpdatedEvent(this, transactionId, status, sms, realOperatorTransactionId));
        eventPublisher.publishEvent(new UpdateTransactionStatusEvent(this, statusDto, transactionId));
    }


    public void resendCallback(String operatorTransactionId) {
        log.info("resend callback ({})", operatorTransactionId);
        eventPublisher.publishEvent(new SendCallbackEvent(this, operatorTransactionId));
    }

    public GimacResponseCallback handleGimacCallback(GimacMerchantPurchaseRequest callback) {
          return transactionDispatcherService.handleGimacCallback(callback);
    }
}
