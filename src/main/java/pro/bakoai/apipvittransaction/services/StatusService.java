package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.core.utils.PVitEncrypterService;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
import pro.bakoai.apipvittransaction.entities.request.AirtelStatusWithCredentialsRequest;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacStatusRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacStatusResponse;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.MerchantCallbackEvent;
import pro.bakoai.apipvittransaction.event.TransactionStatusUpdatedEvent;
import pro.bakoai.apipvittransaction.event.UpdateTransactionStatusEvent;
import pro.bakoai.apipvittransaction.http.entities.AirtelStatusResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.http.services.VisaService;
import pro.bakoai.apipvittransaction.http.services.v2.GimacService;
import pro.bakoai.apipvittransaction.mappers.StatusMapper;
import pro.bakoai.apipvittransaction.mappers.TransactionMapper;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class StatusService {
    private final AirtelService airtelService;
    private final MoovService moovService;
    private final VisaService visaService;
    private final Helper helper;
    private final TransactionRepository transactionRepository;
    private final TransactionFinalRepository transactionFinalRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionMapper transactionMapper;
    private final StatusMapper statusMapper;
    private final GimacService gimacService;
    private final PVitEncrypterService encrypterService;

    public void refreshStatus(String operatorTransactionId) {
        log.info("### StatusService.refreshStatus({})", operatorTransactionId);


        Optional<Transaction> transaction = transactionRepository.findByOperatorTransactionId(operatorTransactionId);

        if (transaction.isPresent()) {
            if (transaction.get().getStatus().equals(TransactionStatus.FAILED) || transaction.get().getStatus().equals(TransactionStatus.AMBIGUOUS) || transaction.get().getStatus().equals(TransactionStatus.PENDING)) {
                InternalTransactionStatusDto internalTransactionStatusDto = getTransactionStatus(transaction.get());
                proceedStatusV2(transaction.get(), internalTransactionStatusDto);
            }
            return;
        }

        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findByOperatorTransactionId(operatorTransactionId);
        transactionFinal.ifPresent(value -> {
            if (value.getStatus().equals(TransactionStatus.FAILED) || value.getStatus().equals(TransactionStatus.AMBIGUOUS) || value.getStatus().equals(TransactionStatus.PENDING))
                proceedStatusV2(value, getTransactionStatus(value));
        });
    }


    public void cronRefreshPendingStatus(int transactionLimit, int startMinutes, int endMinutes, TransactionStatus status) {
        log.debug("#### StatusService.cronGetStatus({}, {}, {}, {}) ##########", transactionLimit, startMinutes, endMinutes, status);
        Pageable pageable = PageRequest.of(0, transactionLimit);

        log.debug("startMinutes {}", LocalDateTime.now().minusMinutes(startMinutes).withNano(0));
        log.debug("endMinutes {}", LocalDateTime.now().minusMinutes(endMinutes).withNano(0));


        List<Transaction> transactions = transactionRepository.findTransactionsWithinDateRange(Arrays.asList(TransactionStatus.PENDING, TransactionStatus.AMBIGUOUS),
                LocalDateTime.now().minusMinutes(startMinutes).withNano(0),
                LocalDateTime.now().minusMinutes(endMinutes).withNano(0),
                pageable);

        transactions.forEach(transaction -> {
            InternalTransactionStatusDto st = getTransactionStatus(transaction);
            log.info("Status {}", st);
            proceedStatusV2(transaction, st);
        });
    }

    public void cronRefreshPendingStatusByOperatorInSeconds(
            int transactionLimit,
            int startSeconds,
            int endSeconds,
            TransactionStatus status,
            Operator operator,
            TransactionOperation operation
    ) {
        log.debug("#### StatusService.cronGetStatus(seconds) ({}, {}, {}, {}, {}, {}) ##########",
                transactionLimit, startSeconds, endSeconds, status, operator, operation);

        if (transactionLimit <= 0) {
            log.warn("transactionLimit must be > 0 (was {})", transactionLimit);
            return;
        }
        if (startSeconds < 0 || endSeconds < 0) {
            log.warn("startSeconds/endSeconds must be >= 0 (was {}/{}).", startSeconds, endSeconds);
            return;
        }
        if (startSeconds <= endSeconds) {
            log.warn("startSeconds must be strictly greater than endSeconds (was {}/{}).", startSeconds, endSeconds);
            return;
        }

        Pageable pageable = PageRequest.of(0, transactionLimit);

        LocalDateTime now = LocalDateTime.ofInstant(
                Instant.now().truncatedTo(ChronoUnit.SECONDS),
                ZoneId.systemDefault()
        );

        LocalDateTime startBoundary = now.minusSeconds(startSeconds);
        LocalDateTime endBoundary   = now.minusSeconds(endSeconds);

        log.debug("Window: [{} , {}]", startBoundary, endBoundary);

        List<Transaction> transactions;
        if (operator == null) {
            transactions = transactionRepository.findTransactionsWithinDateRangeByOperation(
                    Arrays.asList(TransactionStatus.PENDING, TransactionStatus.AMBIGUOUS),
                    Collections.singletonList(operation),
                    startBoundary,
                    endBoundary,
                    pageable
            );
        } else {
            transactions = transactionRepository.findTransactionsWithinDateRangeByOperator(
                    Arrays.asList(TransactionStatus.PENDING, TransactionStatus.AMBIGUOUS),
                    Collections.singletonList(operator),
                    Collections.singletonList(operation),
                    startBoundary,
                    endBoundary,
                    pageable
            );
        }

        transactions.forEach(tx -> {
            InternalTransactionStatusDto st = getTransactionStatus(tx);
            log.info("Status {}", st);
            proceedStatusV2(tx, st);
        });
    }

    public void cronRefreshPendingStatusByOperator(int transactionLimit, int startMinutes, int endMinutes, TransactionStatus status, Operator operator, TransactionOperation operation) {
        log.debug("#### StatusService.cronGetStatus({}, {}, {}, {}) ##########", transactionLimit, startMinutes, endMinutes, status);
        Pageable pageable = PageRequest.of(0, transactionLimit);

        log.debug("startMinutes {}", LocalDateTime.now().minusMinutes(startMinutes).withNano(0));
        log.debug("endMinutes {}", LocalDateTime.now().minusMinutes(endMinutes).withNano(0));

        List<Transaction> transactions;

        if (operator == null) {
            transactions = transactionRepository.findTransactionsWithinDateRangeByOperation(
                    Arrays.asList(TransactionStatus.PENDING, TransactionStatus.AMBIGUOUS),
                    Collections.singletonList(operation),
                    LocalDateTime.now().minusMinutes(startMinutes).withNano(0),
                    LocalDateTime.now().minusMinutes(endMinutes).withNano(0),
                    pageable);
        } else {
            transactions = transactionRepository.findTransactionsWithinDateRangeByOperator(
                    Arrays.asList(TransactionStatus.PENDING, TransactionStatus.AMBIGUOUS),
                    Collections.singletonList(operator),
                    Collections.singletonList(operation),
                    LocalDateTime.now().minusMinutes(startMinutes).withNano(0),
                    LocalDateTime.now().minusMinutes(endMinutes).withNano(0),
                    pageable);
        }

        transactions.forEach(transaction -> {
            InternalTransactionStatusDto st = getTransactionStatus(transaction);
            log.info("Status {}", st);
            proceedStatusV2(transaction, st);
        });
    }

    public void cronCheckSuccessTransactionOnEventTable() {
        log.info("### cronCheckSuccessTransactionOnEventTable() ###");

        List<Transaction> transactions = transactionRepository.findAllByStatus(TransactionStatus.SUCCESS);

        transactions.forEach(this::moveAndDeleteTransaction);
    }


    private String getStatusFromOperatorStatus(AbstractTransaction transaction) {
        switch (transaction.getOperator()) {
            case AIRTEL_MONEY -> {
                return airtelService
                        .getAirtelStatus(transaction.getOperatorTransactionId(), transaction.getCountry(), transaction.getCurrency(), transaction.getOperation(), "B2C")
                        .getStatus()
                        .name();
            }
            case MOOV_MONEY -> {
                return moovService
                        .getStatus(transaction.getOperatorTransactionId(), Helper.generateUniqueRequestReference(helper.getNextValTransactionSeq()))
                        .getStatus();
            }
            case VISA_MASTERCARD -> {
                if (transaction.getVisaReference() == null) return "AMBIGUOUS";
                return visaService.getVisaStatusV2(transaction.getVisaReference()).getStatus();
            }

            default -> {
                return "AMBIGUOUS";
            }
        }
    }


    private void moveAndDeleteTransaction(Transaction transaction) {
        TransactionFinal transactionFinal = transactionMapper.toTransactionFinal(transaction);
        transactionFinalRepository.save(transactionFinal);
        transactionRepository.delete(transaction);
    }

    public TransactionStatus getStatus(AbstractTransaction transaction) {
        if (transaction.getApiSource() != null && transaction.getApiSource().equals(ApiSource.GIMAC))
            return gimacCheckStatus(transaction).getStatus();

        switch (transaction.getOperator()) {
            case AIRTEL_MONEY -> {
                return airtelService.getAirtelStatus(transaction.getOperatorTransactionId(), transaction.getCountry(), transaction.getCurrency(), transaction.getOperation(), "B2C").getStatus();
            }
            case MOOV_MONEY -> {
                String reference = Helper.generateUniqueRequestReference(helper.getNextValTransactionSeq());
                return TransactionStatus.valueOf(moovService.getStatus(transaction.getOperatorTransactionId(), reference).getStatus());
            }
            case VISA_MASTERCARD -> {
                if (transaction.getVisaReference() == null) return TransactionStatus.AMBIGUOUS;
                return TransactionStatus.valueOf(visaService.getVisaStatusV2(transaction.getVisaReference()).getStatus());
            }
            default -> {
                log.error("error on get status unknown operator");
                throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
            }
        }
    }

    public String getRealOperatorTransactionId(AbstractTransaction transaction) {
        switch (transaction.getOperator()) {
            case AIRTEL_MONEY -> {
                return airtelService.getAirtelStatus(transaction.getOperatorTransactionId(), transaction.getCountry(), transaction.getCurrency(), transaction.getOperation(), "B2C").getRealReferenceId();
            }
            case MOOV_MONEY -> {
                String reference = Helper.generateUniqueRequestReference(helper.getNextValTransactionSeq());
                return moovService.getStatus(transaction.getOperatorTransactionId(), reference).getRealReferenceId();
            }
            case VISA_MASTERCARD -> {
                if (transaction.getVisaReference() == null) return TransactionStatus.AMBIGUOUS.name();
                return visaService.getVisaStatusV2(transaction.getVisaReference()).getOperatorReference();
            }
            default -> {
                log.error("error on get status unknown operator");
                throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
            }
        }
    }

    public InternalTransactionStatusDto getTransactionStatus(AbstractTransaction transaction) {
        if (transaction.getApiSource() != null && transaction.getApiSource().equals(ApiSource.GIMAC))
            return gimacCheckStatus(transaction);

        if (transaction.getAccountOperation().getCredentialsClientId() != null && transaction.getOperator().equals(Operator.AIRTEL_MONEY)) {
            return getStatusWithCredentials(transaction);
        }

        switch (transaction.getOperator()) {
            case AIRTEL_MONEY -> {
                return statusMapper.toTransactionStatusDto(
                        airtelService
                                .getAirtelStatus(transaction.getOperatorTransactionId(), transaction.getCountry(), transaction.getCurrency(), transaction.getOperation(), "B2C")
                );
            }
            case MOOV_MONEY -> {
                return statusMapper.toTransactionStatusDto(
                        moovService.getStatus(transaction.getOperatorTransactionId(), Helper.generateUniqueRequestReference(helper.getNextValTransactionSeq()))
                );
            }
            case VISA_MASTERCARD -> {
//                if (transaction.getVisaReference() == null) return null;
                return statusMapper.toTransactionStatusDto(
                        visaService.getVisaStatusV2(transaction.getVisaReference())
                );
            }

            default -> {
                return null;
            }
        }
    }

    private InternalTransactionStatusDto gimacCheckStatus(AbstractTransaction transaction) {
        log.info("gimac check status {}", transaction.getOperatorTransactionId());

        GimacStatusRequest.GimacStatusRequestBuilder builder = GimacStatusRequest.builder();

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            builder.asAcquirer(transaction.getIntent().equals("request_to_pay") ? null : true);
            builder.asIssuer(transaction.getIntent().equals("request_to_pay") ? true : null);
            builder.reference(transaction.getIntent().equals("request_to_pay") ? transaction.getOperatorTransactionId() : transaction.getPurchaseReference());
            builder.intent(transaction.getIntent());
        }

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            builder.asIssuer(true);
            builder.asAcquirer(false);
            builder.intent(transaction.getIntent());
            builder.reference(transaction.getOperatorTransactionId());
        }

        GimacStatusRequest request = builder.build();
        GimacStatusResponse response = gimacService.getStatus(request).get(0);

        TransactionStatus status = normalizeGimacTransactionStatus(transaction.getIntent(), response.getStatus());

        return statusMapper.toTransactionStatusDto(
                transaction.getOperatorTransactionId(),
                status,
                response.getUpdateMessage(),
                response.getVoucherCode(),
                transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? response.getAcquirerReference() : response.getIssuerReference());
    }

    private TransactionStatus normalizeGimacTransactionStatus(String intent, String responseStatus) {
        if (intent.equals("request_to_pay")) {
            return switch (responseStatus) {
                case "REJECTED", "FAILED" -> TransactionStatus.FAILED;
                case "CANCELED" -> TransactionStatus.CANCELED;
                case "SUSPECTED", "AMBIGUOUS" -> TransactionStatus.AMBIGUOUS;
                default -> TransactionStatus.PENDING;
            };
        }

        return TransactionStatus.valueOf(responseStatus);
    }

    private InternalTransactionStatusDto getStatusWithCredentials(AbstractTransaction transaction) {
        log.info("get status with credentials for transaction {}", transaction.getOperatorTransactionId());

        AccountOperation account = transaction.getAccountOperation();

        if (Objects.requireNonNull(transaction.getOperator()) == Operator.AIRTEL_MONEY) {
            String clientId = encrypterService.decryptString(account.getCredentialsClientId());
            String clientSecret = encrypterService.decryptString(account.getCredentialsClientSecret());
            AirtelStatusWithCredentialsRequest request = statusMapper.toAirtelStatusWithCredentials(transaction, clientId, clientSecret);
            AirtelStatusResponse response = airtelService.getAirtelStatusWithCredentials(request);
            return statusMapper.toTransactionStatusDto(response);
        }

        log.error("No get status with credentials for transaction {}", transaction.getOperatorTransactionId());
        throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
    }

    public void proceedStatusV2(AbstractTransaction transaction, InternalTransactionStatusDto status) {
        log.info("proceedStatusV2({}, {})", transaction.getOperatorTransactionId(), status.getStatus());
        eventPublisher.publishEvent(new UpdateTransactionStatusEvent(this, status, transaction.getOperatorTransactionId()));
    }
}
