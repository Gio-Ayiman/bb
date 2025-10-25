package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pro.bakoai.apipvittransaction.event.MerchantCallbackEvent;
import pro.bakoai.apipvittransaction.services.TransactionDispatcherService;

@Slf4j
@Component
@RequiredArgsConstructor
public class MerchantCallbackListener {
    private final TransactionDispatcherService transactionDispatcherService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMerchantCallbackEvent(MerchantCallbackEvent event) {
        log.info("Merchant callback event: {}", event.getTransactionId());
        transactionDispatcherService.processMerchantCallback(event.getTransactionId());
    }

}
