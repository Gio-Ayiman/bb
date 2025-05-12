package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.services.CronService;

@Getter
@Setter
public class AlertInactiveMerchantsEvent extends ApplicationEvent {
    private int monthToLock;
    private int daysToPrevent;

    public AlertInactiveMerchantsEvent(Object object, int monthToLock, int daysToPrevent) {
        super(object);
        this.monthToLock = monthToLock;
        this.daysToPrevent = daysToPrevent;
    }
}
