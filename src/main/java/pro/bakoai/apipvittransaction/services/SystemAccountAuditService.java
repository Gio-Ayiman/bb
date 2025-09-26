package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.NotificationProperties;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.SystemAccountAudit;
import pro.bakoai.apipvittransaction.entities.SystemAccount;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.http.entities.AirtelStatusResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.event.UpdateAccountCommissionBalanceEvent;
import pro.bakoai.apipvittransaction.http.entities.AirtelStatusResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.mappers.SystemAccountAuditMapper;
import pro.bakoai.apipvittransaction.repositories.SystemAccountAuditRepository;
import pro.bakoai.apipvittransaction.services.fees.airtel.CommissionCreated;
import pro.bakoai.apipvittransaction.utils.NotificationUtil;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemAccountAuditService {
    private final SystemAccountAuditRepository systemAccountAuditRepository;
    private final SystemAccountAuditMapper systemAccountAuditMapper;
    private final AirtelService airtelService;
    private final ApplicationEventPublisher eventPublisher;


    @Transactional
    public SystemAccountAudit save(CommissionCreated commissionCreated) {
        log.info("Saving commission internal fees with reference {}", commissionCreated.getCommissionReference());
        log.debug("Saving commission internal fees {}", commissionCreated);

        SystemAccountAudit systemAccountAudit = systemAccountAuditMapper.toSystemAccountAudit(commissionCreated);

        return systemAccountAuditRepository.save(systemAccountAudit);
    }

    @Transactional
    public SystemAccountAudit update(SystemAccountAudit systemAccountAudit) {
        log.info("Updating system account audit {}", systemAccountAudit);
        return systemAccountAuditRepository.save(systemAccountAudit);
    }

    @Transactional
    public SystemAccountAudit save(CommissionCreated commissionCreated, RepatriationMode mode, RepatriationStatus status, SystemAccount systemAccount, Type type, Operator operator, TransactionOperation operation, LocalDateTime transactionDate, Double balanceBefore, Double balanceAfter) {
        log.info("Saving commission internal fees with reference {}", commissionCreated.getCommissionReference());

        SystemAccountAudit systemAccountAudit = systemAccountAuditMapper.toSystemAccountAudit(commissionCreated, mode, status, systemAccount, type, operator, operation, transactionDate, balanceBefore, balanceAfter);
        return systemAccountAuditRepository.save(systemAccountAudit);
    }

    public List<SystemAccountAudit> getAutoRepatriation() {
        log.info("Getting auto repatriation internal fees");

        return systemAccountAuditRepository.findAll()
                .stream()
                .filter(repatriation -> repatriation.getMode().equals(RepatriationMode.AUTO))
                .collect(Collectors.toList());
    }


    public NotificationDto formatMessage(SystemAccountAudit systemAccountAudit, NotificationChannel channel, NotificationProperties notificationProperties) {
        log.info("Sending notification internal fees {}", systemAccountAudit.getReference());

        String type = TransactionOperation.getReadableFrenchName(systemAccountAudit.getOperation());
        String formattedDate = systemAccountAudit.getTransactionDate().minusDays(1).format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));


        Map<String, String> params = Map.of(
                "type", type,
                "reference", systemAccountAudit.getReference(),
                "date", formattedDate,
                "amount", String.valueOf(systemAccountAudit.getAmount()),
                "currency", systemAccountAudit.getCurrency(),
                "phoneNumber", systemAccountAudit.getPhoneNumber()
        );

        String message = NotificationUtil.formatMessage(notificationProperties.getRepatriationPvitMessage(), params);

        if (message == null) {
            log.error("Message for repatriation internal fees is null");
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }

        if (!systemAccountAudit.isSuccess()) {
            message = "ECHEC ".concat(message);
        }

        return NotificationDto.builder()
                .title(notificationProperties.getRepatriationPvitFeesTitle())
                .message(message)
                .recipients(String.join(",", notificationProperties.getRepatriationPvitFeesRecipients()))
                .channel(channel.getValue())
                .build();

    }

    ;

    public List<SystemAccountAudit> findByModeAndTypeAndStatusAndOperator(RepatriationMode mode, Type type, RepatriationStatus status, Operator operator) {
        return systemAccountAuditRepository.findByModeAndTypeAndStatusAndOperator(mode, type, status, operator);
    }

    public Optional<SystemAccountAudit> findByReference(String reference) {
        return systemAccountAuditRepository.findByReference(reference);
    }

    public void updateAmbiguousCommission(String reference) {
        log.info("### AirtelStandardCommissionProcessor.updateAmbiguousCommission({}) ###", reference);
        Optional<SystemAccountAudit> audit = findByReference(reference);

        if (audit.isPresent()) {
            if (audit.get().getStatus().equals(RepatriationStatus.AMBIGUOUS)) {

                String type = Helper.getAirtelTypeTransaction(audit.get().getSystemAccount().getRepatriationAccountType());
                AirtelStatusResponse response = airtelService.getAirtelStatus(audit.get().getReference(), "GA", "CFA", TransactionOperation.GIVE_CHANGE, type);

                audit.get().setStatus(Helper.repatriationStatusOf(response.getStatus()));

                if (response.getStatus().equals(TransactionStatus.FAILED) || response.getStatus().equals(TransactionStatus.AMBIGUOUS)) {
                    audit.get().setStatus(RepatriationStatus.FAILED);
                    audit.get().setSuccess(false);
                    eventPublisher.publishEvent(new UpdateAccountCommissionBalanceEvent(this, audit.get().getAmount(), audit.get().getOperator(), audit.get().getOperation(), audit.get().getCurrency(), null, Sens.CREDIT, LocalDateTime.now(), Type.REFUND_COMMISSION));
                }

                systemAccountAuditRepository.save(audit.get());
            }
        } else {
            log.info("Audit {} non trouvee", reference);
        }
    }

    /*public void refreshStatus(String commissionReference) {
        log.info("refreshStatus called {}", commissionReference);

        SystemAccountAudit audit = systemAccountAuditRepository.findByReference(commissionReference).orElseThrow(() -> new UnprocessableOperationException(ErrorEnum.ENTITY_NOT_FOUND, commissionReference));

        if (audit.getOperator().equals(Operator.AIRTEL_MONEY) && audit.getType().equals(Type.DEBIT_COMMISSION)) {
            String type = Helper.getAirtelTypeTransaction(audit.getSystemAccount().getRepatriationAccountType());
            AirtelStatusResponse response = airtelService.getAirtelStatus(audit.getReference(), "GA", "CFA", TransactionOperation.GIVE_CHANGE, type);

            if (response.getStatus().equals(TransactionStatus.SUCCESS))
        }

    }*/

}
