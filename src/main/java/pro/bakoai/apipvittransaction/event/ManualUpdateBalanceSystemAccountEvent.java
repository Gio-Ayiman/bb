package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.enums.Sens;

@Getter
@Setter
public class ManualUpdateBalanceSystemAccountEvent extends ApplicationEvent {
    private SystemAccount systemAccount;
    private Double amount;
    private Sens sens;


    public ManualUpdateBalanceSystemAccountEvent(Object object, SystemAccount account, Double amount, Sens sens) {
        super(object);
        this.systemAccount = account;
        this.amount = amount;
        this.sens = sens;
    }
}
