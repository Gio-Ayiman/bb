package pro.bakoai.apipvittransaction.event.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.event.ManualUpdateBalanceSystemAccountEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class ManualUpdateBalanceSystemAccountListener {

    public void onManualUpdateBalance(ManualUpdateBalanceSystemAccountEvent event) {
        log.info("onManualUpdateBalance");


    }
}
