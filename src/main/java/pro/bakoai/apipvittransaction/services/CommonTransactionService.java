package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.consts.Environment;
import pro.bakoai.apipvittransaction.core.exceptions.ExistingTransactionReferenceException;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.mappers.TransactionTestMapper;
import pro.bakoai.apipvittransaction.repositories.RepatriationTransactionRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionTestRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommonTransactionService {

    private final AccountOperationService accountOperationService;
    private final FeeScheduleService feeScheduleService;
    private final TransactionTestMapper transactionTestMapper;
    private final TransactionRepository transactionRepository;
    private final TransactionFinalRepository transactionFinalRepository;
    private final TransactionTestRepository transactionTestRepository;
    private final UrlService urlService;
    private final RepatriationTransactionRepository repatriationTransactionRepository;

    public Boolean isTestAccount(String operationCode) {
        log.info("Checking if account is a test account for operation code: {}", operationCode);

        AccountOperation accountOperation = accountOperationService.getOneByCode(operationCode);
        return accountOperation.getEnvironment().equals(Environment.TEST);
    }

    public AccountOperation getAccountOperationFromRequest(TransactionRequest request) {
        log.info("");

        return accountOperationService.getOneByCode(request.getTransAccountOperation());
    }

    public Transaction createTransactionFromRequest(TransactionRequest request, AccountOperation accountOperation, ApiSource apiSource) {

//        Double signedAmount = request.getTransOperation().equals(TransactionOperation.GIVE_CHANGE) ? -request.getTransAmount() : request.getTransAmount();

        return Transaction.builder()
                .createdAt(LocalDateTime.now())
                .createdBy(accountOperation.getCode())
                .updatedBy(accountOperation.getCode())
                .agent(request.getTransAgent())
                .callbackUrl(request.getTransCallbackUrl())
                .callbackUrlCode(request.getTransCallbackUrlCode())
                .redirectionUrlCode(request.getTransRedirectionUrlCode())
                .failedRedirectionUrlCode(request.getTransFailedRedirectionUrlCode())
                .charge(request.getTransCharge())
                .opCharge(request.getTransOpCharge())
                .freeInfo(request.getTransFree())
                .transactionId(request.getTransRef())
                .amount(request.getTransAmount())
                .msisdn(request.getTransMsisdn())
                .currency(request.getTransCurrency())
                .operation(request.getTransOperation())
                .operationAccount(request.getTransAccountOperation())
                .operator(request.getTransOperator())
                .type(request.getTransType())
                .service(request.getTransService())
                .status(TransactionStatus.PENDING)
                .country(request.getTransCountry())
                .isDeleted(Boolean.FALSE)
                .callbackContentType(request.getTransCallbackContentType())
                .accountOperation(accountOperation)
                .transactionDate(LocalDateTime.now())
                .apiSource(apiSource)
                .build();
    }

    public Double calculateFees(Transaction transaction, AccountOperation accountOperation) {
        return feeScheduleService.feesCalculationV2(accountOperation, transaction.getOperation(), transaction.getOperator().name(), Math.abs(transaction.getAmount()));
    }

    public Double calculateFees(Transaction transaction) {
        return feeScheduleService.feesCalculationV2(transaction.getAccountOperation(), transaction.getOperation(), transaction.getOperator().name(), transaction.getAmount());
    }

    public Double calculateOperatorFees(Transaction transaction) {
        return feeScheduleService.operatorFeesScheduleCalculation(transaction.getOperation(), transaction.getOperator().name(), transaction.getAmount());
    }

    public Double getMinAmount(String operatorCode) {
        return feeScheduleService.getMin(operatorCode);
    }

    public TransactionTest toTransactionTest(AbstractTransaction transaction) {
        return transactionTestMapper.toTransactionTest(transaction);
    }

    public void checkTransactionReference(String transactionId, String accountOperationCode, TransactionOperation operation) {
        log.info("### CommonTransactionService.checkTransactionReference({}, {}, {})", transactionId, accountOperationCode, operation);

        LocalDateTime dateCompare = LocalDateTime.now().minusMonths(3);
        Long merchantId = accountOperationService.getOneByCode(accountOperationCode).getMerchant().getId();

        boolean exists = checkInTransaction(transactionId, merchantId, operation, dateCompare) ||
                checkInTransactionFinal(transactionId, merchantId, operation, dateCompare) ||
                checkInTransactionTest(transactionId, merchantId, operation, dateCompare);

        if (exists) {
            log.error("### ERROR. Transaction with reference {} already exists in recent records", transactionId);
            throw new ExistingTransactionReferenceException(transactionId);
        }
    }

    private boolean checkInTransaction(String transactionId, Long merchantId, TransactionOperation operation, LocalDateTime dateCompare) {
        log.info("transactionId: {}, merchantId {}, operation {}, dateCompare {}", transactionId, merchantId, operation, dateCompare);
        return transactionRepository.findByTransactionIdAndMerchantAndOperation(transactionId, merchantId, operation)
                .map(transaction -> transaction.getTransactionDate().isAfter(dateCompare))
                .orElse(false);
    }

    private boolean checkInTransactionFinal(String transactionId, Long merchantId, TransactionOperation operation, LocalDateTime dateCompare) {
        log.info("transactionId: {}, merchantId {}, operation {}, dateCompare {}", transactionId, merchantId, operation, dateCompare);
        return transactionFinalRepository.findByTransactionIdAndMerchantAndOperation(transactionId, merchantId, operation)
                .map(transaction -> transaction.getTransactionDate().isAfter(dateCompare))
                .orElse(false);
    }

    private boolean checkInTransactionTest(String transactionId, Long merchantId, TransactionOperation operation, LocalDateTime dateCompare) {
        log.info("transactionId: {}, merchantId {}, operation {}, dateCompare {}", transactionId, merchantId, operation, dateCompare);
        return transactionTestRepository.findByTransactionIdAndMerchantAndOperation(transactionId, merchantId, operation)
                .map(transaction -> transaction.getTransactionDate().isAfter(dateCompare))
                .orElse(false);
    }

    public String getUrlValue(String urlCode) {
        return urlService.getUrlValue(urlCode);
    }

    public Double getAmountPendingTransaction(AccountOperation accountOperation) {
        List<Transaction> transactions = transactionRepository.findAllByAccountOperationAndStatus(accountOperation, TransactionStatus.PENDING);

        return transactions.stream()
                .mapToDouble(transaction -> Math.abs(transaction.getAmount()))
                .sum();
    }

    public Double sumPendingDebit(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumPendingDebit({})", accountOperation.getCode());

        return transactionRepository.findAllByAccountOperationAndStatusAndOperation(accountOperation, TransactionStatus.PENDING, TransactionOperation.GIVE_CHANGE)
                .stream()
                .mapToDouble(transaction -> (transaction.getAmount() + transaction.getFees() + transaction.getOpFees()))
                .sum();
    }

    public Double sumAmbiguousDebit(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumAmbiguousDebit({})", accountOperation.getCode());

        return transactionRepository.findAllByAccountOperationAndStatusAndOperation(accountOperation, TransactionStatus.AMBIGUOUS, TransactionOperation.GIVE_CHANGE)
                .stream()
                .mapToDouble(transaction -> (transaction.getAmount() + transaction.getFees() + transaction.getOpFees()))
                .sum();
    }

    public Double sumSuccessUncheckedDebit(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumSuccessUncheckedDebit({})", accountOperation.getCode());

        return transactionRepository.findAllByAccountOperationAndStatusAndOperationAndCheckedAndMerchantFinalTransactionFalse(accountOperation, TransactionStatus.SUCCESS, TransactionOperation.GIVE_CHANGE, false)
                .stream()
                .mapToDouble(transaction -> (transaction.getAmount() + transaction.getFees() + transaction.getOpFees()))
                .sum();
    }

    public Double sumSuccessPaymentUnchecked(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumSuccessPaymentUnchecked({})", accountOperation.getCode());

        return transactionRepository.findAllByAccountOperationAndStatusAndOperationAndCheckedAndMerchantFinalTransactionFalse(accountOperation, TransactionStatus.SUCCESS, TransactionOperation.PAYMENT, false)
                .stream()
                .mapToDouble(Transaction::getAmountReversed)
                .sum();
    }

    public Double sumPendingRepatriation(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumPendingRepatriation({})", accountOperation.getCode());

        return repatriationTransactionRepository.findAllByStatusAndAccountOperationCode(TransactionStatus.PENDING.name(), accountOperation.getCode())
                .stream()
                .mapToDouble(repatriation -> (repatriation.getAmount() + repatriation.getFees()))
                .sum();
    }

    public Double sumAmbiguousRepatriation(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.sumAmbiguousRepatriation({})", accountOperation.getCode());

        return repatriationTransactionRepository.findAllByStatusAndAccountOperationCode(TransactionStatus.AMBIGUOUS.name(), accountOperation.getCode())
                .stream()
                .mapToDouble(repatriation -> (repatriation.getAmount() + repatriation.getFees()))
                .sum();
    }

    public Double getCurrentBalance(AccountOperation accountOperation) {
        log.debug("### CommonTransactionService.getCurrentBalance({})", accountOperation.getCode());

        Double sumSuccessPaymentUnchecked = sumSuccessPaymentUnchecked(accountOperation);
        Double sumUnchecked = transactionRepository.sumUnchecked(accountOperation);
        Double sumUncheckedRepatriation = repatriationTransactionRepository.sumUnchecked(accountOperation.getCode());

        log.info("sumUnchecked {}", sumUnchecked);
        log.info("sumSuccessPaymentUnchecked {}", sumSuccessPaymentUnchecked);
        log.info("sumUncheckedRepatriation {}", sumUncheckedRepatriation);

        return (accountOperation.getBalance() - sumUnchecked) + sumSuccessPaymentUnchecked - (sumUncheckedRepatriation);
    }


    public Optional<Transaction> findTransactionByUrlKey(String urlKey) {
        return transactionRepository.findByUrlKey(urlKey);
    }

    public AccountOperation getAccountByCode(String code) {
        return accountOperationService.getOneByCode(code);
    }
}
