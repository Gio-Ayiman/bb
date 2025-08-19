package pro.bakoai.apipvittransaction.event.listeners;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.MerchantPurchaseUpdateEvent;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class MerchantPurchaseUpdateListener {
    private final GimacTransactionService gimacTransactionService;
    private final ScheduledExecutorService scheduler;

    @EventListener
    public void onMerchantPurchaseUpdate(final MerchantPurchaseUpdateEvent event) {
        scheduler.schedule(() -> {
            gimacTransactionService.updateMerchantPurchase(
                    event.getTransaction(),
                    event.getIssuerTransactionReference(),
                    event.getVoucherCode(),
                    event.getPurchaseReference()
            );
        }, event.getStatusDelaySeconds(), TimeUnit.SECONDS);
    }
}
