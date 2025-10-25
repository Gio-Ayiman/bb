package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;

@Service
@RequiredArgsConstructor
class MerchantCallbackService {
    private final TransactionRepository transactionRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveMerchantResponseCode(String operatorTransactionId, Integer code) {
        transactionRepository.findByOperatorTransactionId(operatorTransactionId)
                .ifPresent(t -> {
                    t.setMerchantResponseCode(code);
                    transactionRepository.save(t);
                });
    }
}