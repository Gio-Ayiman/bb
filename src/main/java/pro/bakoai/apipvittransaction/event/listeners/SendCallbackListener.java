package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.services.TransactionDispatcherService;
import pro.bakoai.apipvittransaction.services.callback.CallbackServiceImpl;

@Slf4j
@Component
@RequiredArgsConstructor
public class SendCallbackListener {
    private final CallbackServiceImpl callbackService;
    private final TransactionDispatcherService transactionDispatcherService;

    @EventListener
    public void onSendCallbackEvent(SendCallbackEvent event) {
        log.info("Sending callback for transaction: {}", event.getTransactionId());

        AbstractTransaction transaction = transactionDispatcherService.findByOperatorTransactionId(event.getTransactionId());

        if ((transaction.getOperation() != TransactionOperation.GIVE_CHANGE)) {
            if (transaction.getStatus() == TransactionStatus.FAILED || transaction.getStatus() == TransactionStatus.SUCCESS) {
                try {
                    callbackService.sendCallback(transaction);
                } catch (Exception e) {
                    log.error("Error sending callback for transaction: {} {}", transaction.getTransactionId(), transaction.getOperation(), e);
                }
            }
        }
    }
}
