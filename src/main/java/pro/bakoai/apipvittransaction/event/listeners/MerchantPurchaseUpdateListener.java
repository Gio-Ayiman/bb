package pro.bakoai.apipvittransaction.event.listeners;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.MerchantPurchaseUpdateEvent;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

@Component
@RequiredArgsConstructor
public class MerchantPurchaseUpdateListener {
    private final GimacTransactionService gimacTransactionService;

    @EventListener
    @Transactional
    public void onMerchantPurchaseUpdate(final MerchantPurchaseUpdateEvent event) {
        gimacTransactionService.updateMerchantPurchase(
                event.getTransaction(),
                event.getIssuerTransactionReference()
        );
    }
}
