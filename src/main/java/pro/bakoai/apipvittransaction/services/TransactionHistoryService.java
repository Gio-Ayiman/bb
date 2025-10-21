package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.repositories.TransactionHistoryRepository;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionHistoryService {
    private final TransactionHistoryRepository transactionHistoryRepository;


    public int archiveOldTransactions(int limitMonth, int limitTrans) {
        LocalDateTime limitDate = LocalDateTime.now().minusMonths(limitMonth);
        return transactionHistoryRepository.archiveOldTransactionHistories(limitDate, limitTrans);
    }
 }
