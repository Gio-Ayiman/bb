package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

@Getter
@Setter
public class AlertInactiveMerchantsEvent extends ApplicationEvent {
    private int inactivityDays;
    private int daysToPrevent;

    public AlertInactiveMerchantsEvent(Object object, int inactivityDays, int daysToPrevent) {
        super(object);
        this.inactivityDays = inactivityDays;
        this.daysToPrevent = daysToPrevent;
    }
}
