package pro.bakoai.apipvittransaction.services.fees.airtel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import pro.bakoai.apipvittransaction.config.NotificationProperties;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.services.SystemAccountAuditService;
import pro.bakoai.apipvittransaction.services.TransactionServiceV2;
import pro.bakoai.apipvittransaction.services.fees.AbstractCommissionProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
public abstract class AbstractAirtelCommissionProcessor extends AbstractCommissionProcessor {
    public AbstractAirtelCommissionProcessor(SystemAccountAuditService systemAccountAuditService, TransactionServiceV2 transactionService, ApplicationEventPublisher eventPublisher, NotificationProperties properties) {
        super(systemAccountAuditService, transactionService, eventPublisher, properties);
    }


    protected boolean isTransactionSuccessful(DisbursementResponse response) {
        return response != null && response.getStatus() != null
                && response.getStatus().getStatus().equals(TransactionStatus.SUCCESS);
    }

    protected DisbursementAirtelRequest buildDisbursementRequest(double amount, String phoneNumber, String type, String reference) {
        return DisbursementAirtelRequest.builder()
                .xCountry("GA")
                .currency("CFA")
                .amount(
                        BigDecimal.valueOf(amount)
                                .setScale(2, RoundingMode.HALF_UP)
                                .doubleValue()
                )
                .type(type)
                .msisdn(phoneNumber)
                .transactionId(reference)
                .reference(reference)
                .build();
    }
}
