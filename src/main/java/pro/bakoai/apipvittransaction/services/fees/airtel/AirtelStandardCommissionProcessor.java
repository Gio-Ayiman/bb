package pro.bakoai.apipvittransaction.services.fees.airtel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.NotificationProperties;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.entities.SystemAccountAudit;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.event.UpdateAccountCommissionBalanceEvent;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;
import pro.bakoai.apipvittransaction.services.SystemAccountAuditService;
import pro.bakoai.apipvittransaction.services.SystemAccountService;
import pro.bakoai.apipvittransaction.services.TransactionServiceV2;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class AirtelStandardCommissionProcessor extends AbstractAirtelCommissionProcessor {

    private final TransactionRepository transactionRepository;

    public AirtelStandardCommissionProcessor(SystemAccountAuditService systemAccountAuditService, TransactionServiceV2 transactionService, ApplicationEventPublisher eventPublisher, NotificationProperties notificationProperties, SystemAccountService systemAccountService, TransactionRepository transactionRepository) {
        super(systemAccountAuditService, transactionService, eventPublisher, notificationProperties);
        this.transactionRepository = transactionRepository;
    }

    @Override
    public boolean supports(Operator operator) {
        return operator == Operator.AIRTEL_MONEY;
    }

    @Override
    public boolean supportsMethod(String method) {
        return "STANDARD".equalsIgnoreCase(method);
    }

    @Override
    public void processCommission() {
        log.info("### AirtelStandardCommissionProcessor.processCommission() ###");

        List<SystemAccountAudit> transactions = systemAccountAuditService.findByModeAndTypeAndStatusAndOperator(
                RepatriationMode.AUTO,
                Type.DEBIT_COMMISSION,
                RepatriationStatus.WAITING,
                Operator.AIRTEL_MONEY
        );


        if (transactions.isEmpty()) {
            log.info("Aucune transaction à traiter pour la commission Airtel (Standard).");
            return;
        }


        transactions.forEach(transaction -> {
            transaction.setStatus(RepatriationStatus.PENDING);
            systemAccountAuditService.update(transaction);

            try {
                String type = Helper.getAirtelTypeTransaction(transaction.getSystemAccount().getRepatriationAccountType());
                DisbursementAirtelRequest request = buildDisbursementRequest(transaction.getAmount(), transaction.getPhoneNumber(), type, transaction.getReference());
                DisbursementResponse response = transactionService.proceedDisbursementAirtel(request);

                RepatriationStatus status = transaction.getStatus();

                if (response.getStatus().getStatus().equals(TransactionStatus.SUCCESS)) status = RepatriationStatus.SUCCESS;
                else if (response.getStatus().getStatus().equals(TransactionStatus.FAILED)) status = RepatriationStatus.FAILED;
                else if (response.getStatus().getStatus().equals(TransactionStatus.AMBIGUOUS)) status = RepatriationStatus.AMBIGUOUS;

                updateCommissionStatus(transaction, transaction.getAmount(), status, status.equals(RepatriationStatus.SUCCESS), transaction.getOperator(), transaction.getOperation());
            } catch (Exception e) {
                log.error("Erreur lors du traitement de la transaction avec référence {} : {}",
                        transaction.getReference(), e.getMessage(), e);

                updateCommissionStatus(transaction, transaction.getAmount(), RepatriationStatus.FAILED, false, transaction.getOperator(), transaction.getOperation());
            }
        });


    }


    @Override
    public void manualRepatriation(Long systemAccountId, Double amount) {

    }
}
