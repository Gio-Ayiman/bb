package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.PsigProcess;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.entities.dtos.PsigMismatchCsv;
import pro.bakoai.apipvittransaction.enums.ErrorType;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.PsigMismatchEvent;
import pro.bakoai.apipvittransaction.repositories.PsigProcessRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.utils.DateUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PsigService {

    private final TransactionFinalRepository transactionRepository;
    private final PsigProcessRepository psigProcessRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TransactionOperation getOperation(String tcCode) {
        if (tcCode == null) {
            log.error("tcCode is null");
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }

        return switch (tcCode) {
            case "T0011" -> TransactionOperation.PAYMENT;
            case "T4212", "T4012" -> TransactionOperation.GIVE_CHANGE;
            default -> null;
        };
    }

    public void checkMatchingTransaction() throws IOException {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        List<TransactionFinal> transactions = transactionRepository.findAllByTransactionDateBetweenAndApiSourceAndStatus(
                startOfDay, endOfDay, ApiSource.GIMAC, TransactionStatus.SUCCESS
        );

        List<PsigProcess> processes = psigProcessRepository.findAllByCreatedAtBetween(startOfDay, endOfDay);

        List<PsigMismatchCsv> psigMismatches = new ArrayList<>();
        List<PsigMismatchCsv> pvitMismatches = new ArrayList<>();

        for (PsigProcess process : processes) {
            String voucherCode = process.getVoucherCode();
            BigDecimal psigAmount = process.getDestinationAmount();

            boolean found = transactions.stream().anyMatch(t ->
                    Objects.equals(t.getVoucherReference(), voucherCode)
                            && Objects.equals(BigDecimal.valueOf(t.getAmount()), psigAmount)
            );

            if (!found) {
                psigMismatches.add(new PsigMismatchCsv(
                        process.getId(),
                        DateUtils.fromMillis(process.getPurchaseDate()),
                        psigAmount.doubleValue(),
                        voucherCode,
                        ErrorType.TRANSACTION_NOT_FOUND
                ));
            }
        }

        for (TransactionFinal transaction : transactions) {
            String voucher = transaction.getVoucherReference();
            BigDecimal amount = BigDecimal.valueOf(transaction.getAmount());

            boolean found = processes.stream().anyMatch(p ->
                    Objects.equals(p.getVoucherCode(), voucher) &&
                            Objects.equals(p.getDestinationAmount(), amount)
            );

            if (!found) {
                pvitMismatches.add(new PsigMismatchCsv(
                        transaction.getId(),
                        transaction.getTransactionDate(),
                        transaction.getAmount(),
                        voucher,
                        ErrorType.PSIG_NOT_FOUND
                ));
            }
        }

        if (!psigMismatches.isEmpty()) {
            eventPublisher.publishEvent(new PsigMismatchEvent(this, psigMismatches, true));
        }

        if (!pvitMismatches.isEmpty()) {
            eventPublisher.publishEvent(new PsigMismatchEvent(this, pvitMismatches, false));
        }
    }

}
