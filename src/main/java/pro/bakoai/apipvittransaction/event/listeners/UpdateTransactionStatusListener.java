package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.RepatriationEvent;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.event.UpdateTransactionStatusEvent;
import pro.bakoai.apipvittransaction.services.TransactionDispatcherService;

@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateTransactionStatusListener {
    private final TransactionDispatcherService transactionDispatcherService;
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    public void onUpdateTransactionStatusEvent(UpdateTransactionStatusEvent event) {
        log.info("Received update transaction status event: {}", event.getOperatorTransactionId());

        AbstractTransaction transaction =  null;

        if (event.getStatusResponse().getApiSource().equals("GIMAC")) {
            if (event.getStatusResponse().getPurchaseReference() != null) transaction = transactionDispatcherService.findByPurchaseReference(event.getStatusResponse().getPurchaseReference());
        } else {
            transaction = transactionDispatcherService.findByOperatorTransactionId(event.getOperatorTransactionId());
        }


        boolean callbackHasAlreadySent = transactionDispatcherService.callbackHasAlreadySent(transaction, event.getStatusResponse());
        if (callbackHasAlreadySent) return;

        if (event.getStatusResponse() != null) {
            transactionDispatcherService.updateTransactionStatus(transaction, event.getStatusResponse());

            publishRepatriationEvent(transaction, event.getStatusResponse().getStatus());
            eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));
        }

    }

    private void publishRepatriationEvent(AbstractTransaction transaction, TransactionStatus status) {
        try {
            if (status.equals(TransactionStatus.SUCCESS) && transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
                eventPublisher.publishEvent(new RepatriationEvent(
                        this,
                        transaction.getAccountOperation().getCode(),
                        transaction.getAmountReversed(),
                        transaction.getOperatorTransactionId(),
                        transaction.getAccountOperation().getBalance() - transaction.getAmountReversed()
                ));
            }

        } catch (Exception e) {
            log.error("Error on repatriation ", e);
        }
    }
}
