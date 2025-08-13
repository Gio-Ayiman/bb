package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

@Getter
public class MerchantPurchaseUpdateEvent extends ApplicationEvent {
    private final Transaction transaction;
    private final String issuerTransactionReference;

    public MerchantPurchaseUpdateEvent(Object source, Transaction transaction, String issuerTransactionReference) {
        super(source);
        this.transaction = transaction;
        this.issuerTransactionReference = issuerTransactionReference;
    }
}
