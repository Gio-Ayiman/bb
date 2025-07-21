package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.PsigProcess;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.repositories.PsigProcessRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PsigService {

    private final TransactionFinalRepository transactionRepository;
    private final PsigProcessRepository psigProcessRepository;

    public void checkMatchingTransaction() {
        log.info("check matching transaction");

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        List<TransactionFinal> transactions = transactionRepository.findAllByTransactionDateBetweenAndApiSourceAndStatus(startOfDay, endOfDay, ApiSource.GIMAC, TransactionStatus.SUCCESS);

        List<PsigProcess> processes = psigProcessRepository.findAllByCreatedAtBetween(startOfDay, endOfDay);

        for (PsigProcess process : processes) {
            String tcCode = process.getTc();
            String psigVoucherCode = process.getVoucherCode();
            BigDecimal psigAmount = process.getDestinationAmount();

            TransactionOperation operation = getOperation(tcCode);

            boolean matchFound = transactions.stream().anyMatch(transaction -> {
                if (!Objects.equals(transaction.getVoucherReference(), psigVoucherCode)) return false;
                if (!Objects.equals(BigDecimal.valueOf(transaction.getAmount()), psigAmount)) return false;

                return false;
            });

            if (!matchFound) {
                log.warn("Aucune correspondance trouvée pour PSIG ID={} (tcCode={}, voucher={}, amount={})",
                        process.getId(), tcCode, psigVoucherCode, psigAmount, psigTransactionId);
            }
        }


    }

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
}
