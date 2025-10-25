package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pro.bakoai.apipvittransaction.event.RepatriationEvent;
import pro.bakoai.apipvittransaction.services.RepatriationService;


@Component
@Slf4j
@RequiredArgsConstructor
public class RepatriationEventListener {
    private final RepatriationService repatriationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRepatriationEvent(RepatriationEvent event) {
        log.info("Initiating repatriation for transaction {}", event.getTransactionReference());
        repatriationService.autoRepatriation(event.getAccountOperationCode(), event.getTransactionAmount(), event.getTransactionReference(), event.getPreviousBalance());
    }
}