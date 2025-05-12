package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.LockMerchantEvent;
import pro.bakoai.apipvittransaction.services.MerchantService;

@Slf4j
@Component
@RequiredArgsConstructor
public class LockMerchantListener {
    private final MerchantService merchantService;

    @EventListener
    public void onLockMerchantEvent(LockMerchantEvent event) {
        log.info("onLockMerchantEvent");

        merchantService.deactivateInactiveMerchants(event.getMonth());
    }
}
