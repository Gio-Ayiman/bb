package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.GimacException;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Operator;
import pro.bakoai.apipvittransaction.entities.Transaction;
import pro.bakoai.apipvittransaction.entities.dtos.GimacRequestUpdate;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.event.SendCallbackEvent;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.mappers.v2.GimacTransactionMapper;
import pro.bakoai.apipvittransaction.repositories.AccountOperationRepository;
import pro.bakoai.apipvittransaction.repositories.OperatorRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GimacTransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountOperationRepository accountOperationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OperatorRepository operatorRepository;
    private final GimacTransactionMapper gimacTransactionMapper;
    private final ApplicationProperties applicationProperties;

    @PersistenceContext
    private EntityManager entityManager;


    @Value("${gimac.bakoai-participant-code}")
    private String gimacParticipantCode;

    @Transactional
    public GimacResponseCallback handleMerchantPurchase(GimacRequest merchantPurchaseRequest) {
        if (merchantPurchaseRequest.getPurchaseReference() == null) {
            return initiateInputGimacTransaction(merchantPurchaseRequest);
        }

        Optional<Transaction> transaction = transactionRepository.findByPurchaseReference(merchantPurchaseRequest.getPurchaseReference());

        if (transaction.isEmpty()) {
            return initiateInputGimacTransaction(merchantPurchaseRequest);
        }

        if (!TransactionStatus.PENDING.equals(transaction.get().getStatus()) || !merchantPurchaseRequest.getState().equals("PENDING")) {
            throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected :" + transaction.get().getPurchaseReference());
        }

        transaction.get().setStatus(TransactionStatus.SUCCESS);
        transaction.get().setRealOperatorTransactionId(merchantPurchaseRequest.getIssuerTransactionReference());
        transaction.get().setResponseCode(applicationProperties.getTransactionSuccessCode());
        transactionRepository.save(transaction.get());


        eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.get().getOperatorTransactionId()));

        return GimacResponseCallback.builder()
                .state("ACCEPTED")
                .acquirerTransactionRef(transaction.get().getPurchaseReference())
                .build();
    }

    public GimacResponseCallback initiateInputGimacTransaction(GimacRequest request) {
        log.info("gimac initiateInputGimacTransaction");

        if (request.getToMember().equals(gimacParticipantCode)) {
            Optional<AccountOperation> accountOperation = accountOperationRepository.findByAlias(request.getWalletDestination());

            if (accountOperation.isEmpty()) {
                log.error("Account operation not found {}", request.getWalletDestination());
                throw new GimacException("WALLET_NOT_FOUND", "This wallet is not found :" + request.getWalletDestination());
            }

            Optional<Operator> operator = operatorRepository.findByParticipantCode(request.getFromMember());

            if (operator.isEmpty()) {
                log.error("Operator not found {}", request.getFromMember());
                throw new GimacException("OPERATOR_NOT_FOUND", "This operator is not found :" + request.getFromMember());
            }

            // TODO : verifier l'unicite d'issuerTransactionRef

            Transaction transaction = gimacTransactionMapper.toTransactionEvent(request, accountOperation.get(), pro.bakoai.apipvittransaction.enums.Operator.valueOf(operator.get().getCode()));
            String reference = Helper.generateOperatorReference(entityManager, transaction);
            transaction.setOperatorTransactionId(reference);
            transactionRepository.save(transaction);

            return GimacResponseCallback.builder()
                    .state("ACCEPTED")
                    .acquirerTransactionRef(transaction.getOperatorTransactionId())
                    .build();
        }

        log.error("Transaction suspected");
        throw new GimacException("SUSPECTED_TRANSACTION", "This transaction is suspected :" + request.getPurchaseReference());
    }

    public void updatePayment(GimacRequestUpdate updateRequest) {
        log.info("gimac updatePayment {}", updateRequest.getVoucherCode());

        Optional<Transaction> transaction = transactionRepository.findByVoucherReference(updateRequest.getVoucherCode());

        if (transaction.isEmpty()) {
            log.error("Transaction not found {}", updateRequest.getVoucherCode());
            throw new GimacException("TRANSACTION_NOT_FOUND", "This transaction is not found :" + updateRequest.getVoucherCode());
        }

        TransactionStatus status = Helper.fromGimacUpdateStatus(updateRequest.getState());
        transaction.get().setStatus(status);
        transaction.get().setSms(updateRequest.getUpdateMessage());

        if (status.equals(TransactionStatus.SUCCESS)) {
            transaction.get().setResponseCode(applicationProperties.getTransactionSuccessCode());
        } else {
            transaction.get().setResponseCode(applicationProperties.hashCode());
        }

        transactionRepository.save(transaction.get());

        if (transaction.get().getMerchantResponseCode() == null && !status.equals(TransactionStatus.PENDING)) {
            eventPublisher.publishEvent(new SendCallbackEvent(this, transaction.get().getOperatorTransactionId()));
        }
    }
}
