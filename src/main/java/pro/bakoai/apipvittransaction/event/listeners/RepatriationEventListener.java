package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.RepatriationEvent;
import pro.bakoai.apipvittransaction.services.RepatriationService;


@Component
@Slf4j
@RequiredArgsConstructor
public class RepatriationEventListener {
    private final RepatriationService repatriationService;

    @Async
    @EventListener
    public void onRepatriationEvent(RepatriationEvent event) {
        log.info("Initiating repatriation for transaction {}", event.getTransactionReference());
        repatriationService.autoRepatriation(event.getAccountOperationCode(), event.getTransactionAmount(), event.getTransactionReference(), event.getPreviousBalance());
    }
}