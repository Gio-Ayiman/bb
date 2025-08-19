package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

@Getter
public class MerchantPurchaseUpdateEvent extends ApplicationEvent {
    private final Transaction transaction;
    private final String issuerTransactionReference;
    private final String voucherCode;
    private final String purchaseReference;
    private final int statusDelaySeconds;

    public MerchantPurchaseUpdateEvent(Object source, Transaction transaction, String issuerTransactionReference, String voucherCode, String purchaseReference, int statusDelaySeconds) {
        super(source);
        this.transaction = transaction;
        this.issuerTransactionReference = issuerTransactionReference;
        this.voucherCode = voucherCode;
        this.purchaseReference = purchaseReference;
        this.statusDelaySeconds = statusDelaySeconds;
    }
}
