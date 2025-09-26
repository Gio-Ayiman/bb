package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.AlertInactiveMerchantsEvent;
import pro.bakoai.apipvittransaction.services.MerchantService;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertInactiveMerchantsListener {
    private final MerchantService merchantService;

    @Async
    @EventListener
    public void onAlertInactiveMerchantsEvent(AlertInactiveMerchantsEvent event) {
        merchantService.sendWarningForExactDay(event.getInactivityDays(), event.getDaysToPrevent());
    }
}
