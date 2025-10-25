package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUpdateTransactionStatusEvent(UpdateTransactionStatusEvent event) {
        log.info("Received update transaction status event: {}", event.getOperatorTransactionId());

        AbstractTransaction transaction = transactionDispatcherService.findByOperatorTransactionId(event.getOperatorTransactionId());

        boolean callbackHasAlreadySent = transactionDispatcherService.callbackHasAlreadySent(transaction, event.getStatusResponse());
        if (callbackHasAlreadySent) return;

        if (event.getStatusResponse() != null) {
            transactionDispatcherService.updateTransactionStatus(transaction, event.getStatusResponse());

            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                executePostCommitActions(transaction);
                            }
                        }
                );
            } else {
                executePostCommitActions(transaction);
            }

            publishRepatriationEvent(transaction, event.getStatusResponse().getStatus());
        }

    }

    private void executePostCommitActions(AbstractTransaction transaction) {
        eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.getOperatorTransactionId()));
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
