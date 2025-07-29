package pro.bakoai.apipvittransaction.entities.dtos;

import pro.bakoai.apipvittransaction.enums.ErrorType;

import java.time.LocalDateTime;

public record PsigMismatchCsv(
        Long id,
        LocalDateTime transactionDate,
        Double amount,
        String voucher,
        ErrorType errorType
) {}