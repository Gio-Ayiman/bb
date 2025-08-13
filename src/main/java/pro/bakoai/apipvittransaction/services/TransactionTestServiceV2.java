package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.MerchantCallbackTestEvent;
import pro.bakoai.apipvittransaction.mappers.TransactionUrlMapper;
import pro.bakoai.apipvittransaction.repositories.TransactionTestRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionUrlRepo;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionTestServiceV2 {
    @Value("${application.transaction-test.failed-amount}")
    private Double transactionTestFailedAmount;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTestRepository transactionTestRepository;
    private final TransactionUrlMapper transactionUrlMapper;
    private final TransactionUrlRepo transactionUrlRepo;


    public TransactionInstantResponse processTransaction(TransactionTest transaction) {
        log.info("TransactionTestServiceV2.processTransaction({})", transaction);

        boolean isFailed = transaction.getAmountReversed() > transactionTestFailedAmount;
        int code = 200;

        transaction.setStatus(!isFailed ? TransactionStatus.SUCCESS : TransactionStatus.FAILED);
        if (isFailed) code = ErrorEnum.OPERATION_ACCOUNT_INSUFFICIENT_BALANCE.getCode();

        transaction.setResponseCode(code);
        TransactionTest saved = transactionTestRepository.save(transaction);

        if (saved.getOperation().equals(TransactionOperation.PAYMENT) || saved.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) publishSendCallback(saved);

        return toResponse(saved);
    }


    public void updateSmsAndMerchantResponseCode(Long id, String sms, int code) {
        int rowsUpdated = transactionTestRepository.updateSmsAndMerchantResponseCode(id, sms, code);

        if (rowsUpdated > 0) {
            log.info("TransactionTest mise à jour avec succès.");
        } else {
            log.info("Aucune mise à jour effectuée.");
        }
    }
    private void publishSendCallback(TransactionTest transactionTest) {
        eventPublisher.publishEvent(new MerchantCallbackTestEvent(this, transactionTest));
    }

    public TransactionInstantResponse toResponse(TransactionTest test) {
        log.info("### TransactionTestServiceV2.toResponse({})", test);


        String mess = null;
        int statusCode = 0;
        TransactionStatus status = (test.getOperation().equals(TransactionOperation.PAYMENT) || test.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) ? TransactionStatus.PENDING : test.getStatus();

        if (test.getOperation().equals(TransactionOperation.PAYMENT) || test.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
            mess = String.format(Message.PAYMENT_PENDING, test.getTransactionId());
            statusCode = 200;
        } else if (test.getOperation().equals(TransactionOperation.GIVE_CHANGE) && test.getStatus().equals(TransactionStatus.SUCCESS)) {
            mess = String.format(Message.GIVE_CHANGE_PAYMENT_SUCCESSFUL, test.getTransactionId());
            statusCode = 200;
        } else if (test.getOperation().equals(TransactionOperation.GIVE_CHANGE) && test.getStatus().equals(TransactionStatus.FAILED)) {
            mess = String.format(Message.GIVE_CHANGE_FAILED, test.getTransactionId());
            statusCode = 400;
        }



        return TransactionInstantResponse.builder()
                .code(statusCode)
                .status(status)
                .message(mess)
                .referenceId(test.getTransactionId())
                .operationAccount(test.getOperationAccount())
                .operator(test.getOperator())
                .internalReferenceId(test.getOperatorTransactionId())
                .build();
    }

    public Optional<TransactionTest> findByOperatorTransactionId(String transactionId) {
        log.info("TransactionTestServiceV2.findByOperatorTransactionId({})", transactionId);

        return transactionTestRepository.findByOperatorTransactionId(transactionId);
    }
}
