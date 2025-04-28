package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;
@Getter
@Setter
public class RepatriationEvent extends ApplicationEvent {
    private final String accountOperationCode;
    private final Double transactionAmount;
    private final String transactionReference;
    private final Double previousBalance;

    public RepatriationEvent(Object source, String accountOperationCode, Double transactionAmount, String transactionReference, Double previousBalance) {
        super(source);
        this.accountOperationCode = accountOperationCode;
        this.transactionAmount = transactionAmount;
        this.transactionReference = transactionReference;
        this.previousBalance = previousBalance;
    }
}
