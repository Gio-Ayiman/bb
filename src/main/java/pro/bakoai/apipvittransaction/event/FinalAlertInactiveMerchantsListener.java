package pro.bakoai.apipvittransaction.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.services.MerchantService;

@Slf4j
@Component
@RequiredArgsConstructor
public class FinalAlertInactiveMerchantsListener {
    private final MerchantService merchantService;

    @Async
    @EventListener
    public void onFinalAlertInactiveMerchantsEvent(FinalAlertInactiveMerchantsEvent event) {
        merchantService.sendWarningsInRange(event.getInactivityDays(), event.getFromDaysBeforeDeactivation(), event.getToDaysBeforeDeactivation());
    }
}
