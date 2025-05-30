package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.services.CronService;

@Getter
@Setter
public class FinalAlertInactiveMerchantsEvent extends ApplicationEvent {
    private int inactivityDays;
    private int fromDaysBeforeDeactivation;
    private int toDaysBeforeDeactivation;

    public FinalAlertInactiveMerchantsEvent(Object object, int inactivityDays, int fromDaysBeforeDeactivation, int toDaysBeforeDeactivation) {
        super(object);
        this.inactivityDays = inactivityDays;
        this.fromDaysBeforeDeactivation = fromDaysBeforeDeactivation;
        this.toDaysBeforeDeactivation = toDaysBeforeDeactivation;
    }
}
