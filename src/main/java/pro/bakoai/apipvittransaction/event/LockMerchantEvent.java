package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

@Getter
@Setter
public class LockMerchantEvent extends ApplicationEvent {
    private int days;

    public LockMerchantEvent(Object object, int days) {
        super(object);
        this.days = days;
    }
}
