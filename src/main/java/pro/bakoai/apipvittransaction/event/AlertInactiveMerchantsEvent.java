package pro.bakoai.apipvittransaction.event;

import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.services.CronService;

public class AlertInactiveMerchantsEvent extends ApplicationEvent {
    public AlertInactiveMerchantsEvent(Object object) {
        super(object);
    }
}
