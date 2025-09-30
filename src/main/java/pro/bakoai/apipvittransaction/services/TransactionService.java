package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.consts.Environment;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.exceptions.EntityNotFoundException;
import pro.bakoai.apipvittransaction.core.exceptions.ExistingTransactionReferenceException;
import pro.bakoai.apipvittransaction.core.exceptions.NullEntityException;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.CollectionAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.http.entities.CollectionResponse;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.http.entities.request.TransactionMoovRequest;
import pro.bakoai.apipvittransaction.http.entities.response.TransactionMoovResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.mappers.TransactionMapper;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionHistoryRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static pro.bakoai.apipvittransaction.enums.Service.RESTFUL;

@Service
@Slf4j
@Transactional
@RequiredArgsConstructor
public class TransactionService {
    private final TransactionMapper transactionMapper;
    private final TransactionRepository transactionRepository;
    private final TransactionFinalRepository transactionFinalRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;
    private final AccountOperationService accountOperationService;
    private final AirtelService airtelService;
    private final MoovService moovService;
    private final KYCService kycService;
    private final TransactionTestService transactionTestService;
    private final CallbackService callbackService;
    private final Helper helper;
    private final BalanceService balanceService;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private EntityManager entityManager;

    public TransactionRequest getOne(Long id) {
        log.info("### TransactionService.getOne({})", id);

        if (id == null) {
            log.error("### ERROR. TransactionService.getOne: TransactionId is null");
            throw new NullEntityException(Long.class);
        }

        Optional<Transaction> transaction = getEntity(id);
        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findById(id);
        Optional<TransactionHistory> transactionHistory = transactionHistoryRepository.findById(id);

        if (transaction.isPresent() && (transactionFinal.isEmpty() && transactionHistory.isEmpty())) {
            return transactionMapper.toTransactionRequest(transaction.get());
        } else if (transactionFinal.isPresent() && transactionHistory.isEmpty()) {
            return transactionMapper.toTransactionRequest(transactionFinal.get());
        } else if (transactionHistory.isPresent()) {
            return transactionMapper.toTransactionRequest(transactionHistory.get());
        }


        throw new UnprocessableOperationException(ErrorEnum.AMBIGUOUS_TRANSACTION, "Transaction with id " + id + " is ambiguous");
    }

    public Optional<Transaction> getEntity(Long id) {
        log.info("### TransactionService.getEntity({})", id);

        return transactionRepository.findById(id);
    }

    public Transaction getByOperatorTransactionId(String operatorTransactionId) {
        log.info("### TransactionService.getByOperatorTransactionId({})", operatorTransactionId);

        return transactionRepository.findByOperatorTransactionId(operatorTransactionId)
                .orElseThrow(() -> new EntityNotFoundException(Transaction.class));
    }

    @Deprecated
    public void updateTransactionStatus(String referenceId, TransactionStatus status, String updatedBy, String operatorReferenceId) {
        log.info("### TransactionService.updateTransactionStatus({})", referenceId);

        Optional<Transaction> optionalTransaction = transactionRepository.findByOperatorTransactionId(referenceId);
        Optional<TransactionFinal> optionalTransactionFinal = transactionFinalRepository.findByTransactionId(referenceId);
        Optional<TransactionTest> optionalTransactionTest = transactionTestService.findByOperationTransactionId(referenceId);

        if (optionalTransaction.isEmpty() && optionalTransactionTest.isEmpty() && optionalTransactionFinal.isEmpty()) {
            log.error("### ERROR. TransactionService.updateTransactionStatus: Transaction with reference {} not found", referenceId);
            return;
        }

        AbstractTransaction transaction = null;
        AccountOperation accountOperation = null;

        if (optionalTransaction.isPresent()) {
            log.info("### TransactionService.updateTransactionStatus: Transaction found in Transaction table");
            transaction = optionalTransaction.get();
            Transaction updated = (Transaction) transactionMapper.updateTransactionStatus(transaction, status, updatedBy);

            accountOperation = accountOperationService.getOneByCode(optionalTransaction.get().getOperationAccount());

            CompletableFuture<CallbackResponse> completableFuture = callbackService.sendCallBack(transaction, accountOperation.getMerchant().getId(), operatorReferenceId);

            TransactionFinal transactionFinal = transactionMapper.toTransactionFinal(updated);
            transactionFinalRepository.save(transactionFinal);
            transactionRepository.delete(optionalTransaction.get());

            completableFuture.thenAccept(callbackResponse -> {
                transactionFinal.setMerchantResponseCode(callbackResponse == null ? 0 : callbackResponse.getResponseCode());
                transactionFinalRepository.save(transactionFinal);
            });
        } else if (optionalTransactionFinal.isPresent()) {
            log.info("### TransactionService.updateTransactionStatus: Transaction found in TransactionFinal table");
            transaction = optionalTransactionFinal.get();
            TransactionFinal updated = (TransactionFinal) transactionMapper.updateTransactionStatus(optionalTransactionFinal.get(), status, updatedBy);

            accountOperation = accountOperationService.getOneByCode(optionalTransactionFinal.get().getOperationAccount());

            callbackService.sendCallBack(transaction, accountOperation.getMerchant().getId(), operatorReferenceId);
            transactionFinalRepository.save(updated);
        } else {
            log.info("### TransactionService.updateTransactionStatus: Transaction found in TransactionTest table");
            transaction = optionalTransactionTest.get();
            TransactionTest updated = (TransactionTest) transactionMapper.updateTransactionStatus(optionalTransactionTest.get(), status, updatedBy);

            accountOperation = accountOperationService.getOneByCode(optionalTransactionTest.get().getOperationAccount());

            transactionTestService.save(updated);
            callbackService.sendCallBack(transaction, accountOperation.getMerchant().getId(), operatorReferenceId);
        }


        Double totalAmount = transaction.getAmount();

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE))
            if (transaction.getCharge().equals(TransactionCharge.MERCHANT))
                totalAmount = transaction.getAmount() - transaction.getFees();

        if (status.equals(TransactionStatus.SUCCESS)) {
            Sens sens = null;

            if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
                sens = Sens.CREDIT;
            } else if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
                sens = Sens.DEBIT;
            }

            accountOperationService.updateBalance(transaction.getOperationAccount(), totalAmount, sens);
        }
    }

    public Object createTransaction(TransactionRequest request) {
        log.info("### TransactionService.createTransaction({})", request);

        if (request == null) {
            log.error("### ERROR. TransactionService.createTransaction: entity passed is null : {}", TransactionRequest.class.getSimpleName());
            throw new NullEntityException(TransactionRequest.class);
        }

        AccountOperation accountOperation = accountOperationService.getOneByCode(request.getTransAccountOperation());

        if (request.getTransAmount() + accountOperation.getBalance() > accountOperation.getMaxBalance()) {
            log.error("### ERROR TransactionWebService.createWebTransaction() : Operation Account balance has been reached");
            throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_BALANCE_REACHED);
        }

        Transaction transaction = transactionMapper.createTransaction(request, accountOperation.getCode(), accountOperation);

        return switchOperationAndSave(transaction, accountOperation);
    }


    //    @Scheduled(cron = "${transaction.migration.cron}")
    public void migrateTransactionsToHistory() {
        log.info("### TransactionService.migrateTransactionsToHistory()");

        LocalDateTime start = LocalDateTime.now().minusDays(30);
        List<TransactionFinal> transactions = transactionFinalRepository.findAllByCreatedAtBetween(start, LocalDateTime.now());

        transactions.forEach(transaction -> {
            transactionHistoryRepository.save(transactionMapper.toTransactionHistory(transaction));
            transactionFinalRepository.delete(transaction);
        });
    }

    private Object switchOperationAndSave(Transaction transaction, AccountOperation accountOperation) {

        Double fees = Helper.calculateRoundedFees(helper.calculateFees(transaction, accountOperation));
        Double opFees = Helper.calculateRoundedFees(helper.calculateOperatorFees(transaction));

        TransactionAmounts transactionAmounts = Helper.getTransactionAmount(transaction, fees, opFees);
        log.info("TRANSACTION AMOUNT => {}", transactionAmounts);


        String reference = helper.generateOperatorReferenceId(transaction);
        transaction.setOperatorTransactionId(reference);
        transaction.setFees(fees);
        transaction.setOpFees(opFees);
        transaction.setAccountOperation(accountOperation);
        transaction.setAmountReversed(transactionAmounts.getAmountToReversed());
        transaction.setAmountSentToOperator(transactionAmounts.getAmountSentToOperator());
        transaction.setMerchantFinalTransaction(Boolean.FALSE);

        Helper.checkAccountBalance(transaction, accountOperation, fees, opFees, accountOperation.getBalance(), entityManager);
        Helper.checkMinAmount(transaction.getAmountSentToOperator(), helper.getMinAmount(transaction.getOperator()));


        if (transaction.getOperator().equals(Operator.AIRTEL_MONEY)) {
            return airtelTransaction(transaction, transactionAmounts.getAmountSentToOperator(), accountOperation, fees);
        }

        if (transaction.getOperator().equals(Operator.MOOV_MONEY)) {
            return moovTransaction(transaction, transactionAmounts.getAmountSentToOperator(), accountOperation, transaction.getCharge());
        }

        throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED, String.format(ErrorEnum.UNPROCESSABLE_OPERATION.getMessage(), transaction.getOperation(), transaction.getOperator()));
    }

    public TransactionStatusResponse checkStatus(String referenceId, TransactionOperation operation, String accountOperationCode) {
        log.info("### TransactionService.checkStatus({})", referenceId);

        Optional<TransactionFinal> transactionFinal = transactionFinalRepository.findByTransactionIdAndOperationAndAccountOperationCode(referenceId, operation, accountOperationCode);
        if (transactionFinal.isPresent()) return transactionMapper.toTransactionStatusResponse(transactionFinal.get());

        Optional<Transaction> transaction = transactionRepository.findByTransactionIdAndOperationAndAccountOperationCode(referenceId, operation, accountOperationCode);
        if (transaction.isPresent()) return transactionMapper.toTransactionStatusResponse(transaction.get());

        Optional<TransactionTest> transactionTest = transactionTestService.findByTransactionIdAndOperationAndAccountOperationCode(referenceId, operation, accountOperationCode);
        if (transactionTest.isPresent()) return transactionMapper.toTransactionStatusResponse(transactionTest.get());


        Optional<TransactionHistory> transactionHistory = transactionHistoryRepository.findByTransactionIdAndOperationAndAccountOperationCode(referenceId, operation, accountOperationCode);
        if (transactionHistory.isPresent())
            return transactionMapper.toTransactionStatusResponse(transactionHistory.get());

        throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_NOT_FOUND, referenceId);
    }


    public void checkTransactionReference(String transactionId, String accountOperationCode, TransactionOperation operation) {
        log.info("### TransactionService.checkTransactionReference({})", transactionId);
        LocalDateTime dateCompare = LocalDateTime.now().minusMonths(3);
        Long merchantId = accountOperationService.getOneByCode(accountOperationCode).getMerchant().getId();

        Optional<Transaction> optionalTransaction = transactionRepository.findByTransactionIdAndAccountOperationMerchantIdAndOperation(transactionId, merchantId, operation);

        if (optionalTransaction.isPresent()) {

            if (optionalTransaction.get().getCreatedAt().isAfter(dateCompare)) {
                log.error("### ERROR. TransactionService.checkTransactionReference: Transaction with reference {} already exists", transactionId);
                throw new ExistingTransactionReferenceException(transactionId);
            }
        }

        Optional<TransactionFinal> optionalTransactionFinal = transactionFinalRepository.findByTransactionIdAndAccountOperationMerchantIdAndOperation(transactionId, merchantId, operation);
        if (optionalTransactionFinal.isPresent()) {
            if (optionalTransactionFinal.get().getCreatedAt().isAfter(dateCompare)) {
                log.error("### ERROR. TransactionService.checkTransactionReference: Transaction with reference {} already exists", transactionId);
                throw new ExistingTransactionReferenceException(transactionId);
            }
        }

        Optional<TransactionHistory> optionalTransactionHistory = transactionHistoryRepository.findByTransactionIdAndAccountOperationMerchantIdAndOperation(transactionId, merchantId, operation);
        if (optionalTransactionHistory.isPresent()) {
            if (optionalTransactionHistory.get().getCreatedAt().isAfter(dateCompare)) {
                log.error("### ERROR. TransactionService.checkTransactionReference: Transaction with reference {} already exists", transactionId);
                throw new ExistingTransactionReferenceException(transactionId);
            }
        }

        Optional<TransactionTest> optionalTransactionTest = transactionTestService.findByTransactionIdAndAccountOperation_Merchant_Id(transactionId, merchantId, operation);
        if (optionalTransactionTest.isPresent()) {
            if (optionalTransactionTest.get().getCreatedAt().isAfter(dateCompare)) {
                log.error("### ERROR. TransactionService.checkTransactionReference: Transaction with reference {} already exists", transactionId);
                throw new ExistingTransactionReferenceException(transactionId);
            }
        }

    }

    private TransactionInstantResponse moovTransaction(Transaction transaction, Double amount, AccountOperation accountOperation, TransactionCharge chargeOwner) {
        TransactionMoovRequest transactionMoovRequest = transactionMapper.toMoovTransactionRequest(transaction, amount, chargeOwner);

        if (Helper.isRepatriationAccountIsMerchant(entityManager, accountOperation)) {
            String phoneNumber = Helper.normalizeGabonPhoneNumber(Helper.getPhoneNumberOfRepatriationAccountFromOperationAccount(accountOperation));
            log.info("### MOOV MARCHAND REPATRIATION ({}, {})", phoneNumber, transaction.getMsisdn());
            transactionMoovRequest = transactionMapper.toMoovTransactionRequest(transaction, amount, chargeOwner, phoneNumber);
            transaction.setMerchantFinalTransaction(Boolean.TRUE);
        }


        if (accountOperation.getEnvironment().equals(Environment.TEST)) {
            return makeTransactionTest(transaction, amount, accountOperation);
        } else {
            transactionRepository.save(transaction);
        }

        String phoneNumber = Helper.normalizeGabonPhoneNumber(transaction.getMsisdn());

        transactionMoovRequest.setCustomerPhoneNumber(phoneNumber);
        transactionMoovRequest.setCurrency(Const.XAF_CURRENCY);

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
//            eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.DEBIT));
        }

        TransactionMoovResponse response = moovService.createTransaction(transactionMoovRequest);

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (response.getStatus().equals(TransactionStatus.FAILED.name())) {
//                eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.DEBIT));
            }
        }

        String message = getMessage(transaction, response);

        return transactionMapper.toTransactionResponse(response, transaction.getOperator(), transaction.getOperationAccount(), transaction.getTransactionId(), transaction.getOperatorTransactionId(), message, transaction.getOperation(), response.getCode() == 200 ? 200 : 400);
    }

    private static String getMessage(Transaction transaction, TransactionMoovResponse response) {
        String message = String.format(Message.PAYMENT_PENDING, transaction.getTransactionId());

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
//            updateTransactionV2(response.getOriginatorTransactionId(), TransactionStatus.valueOf(response.getStatus()), Const.SYSTEM, null);
            message = response.getStatus().equals(TransactionStatus.SUCCESS.name()) ?
                    String.format(Message.GIVE_CHANGE_PAYMENT_SUCCESSFUL, transaction.getTransactionId()) :
                    String.format(Message.GIVE_CHANGE_FAILED, transaction.getTransactionId());
        }
        return message;
    }

    private Object airtelTransaction(Transaction transaction, Double finalAmount, AccountOperation accountOperation, Double fees) {

        // IF TRANSACTION IS OF PAYMENT TYPE
        if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {

            // IF TRANSACTION IS RESTFUL
            if (transaction.getService().equals(RESTFUL)) {

                if (accountOperation.getEnvironment().equals(Environment.TEST)) {
                    return makeTransactionTest(transaction, finalAmount, accountOperation);
                } else {
                    transactionRepository.save(transaction);
                }

                CollectionAirtelRequest request = transactionMapper.toCollectionAirtelRequest(transaction, transaction.getCountry(), finalAmount);

                CollectionResponse response = airtelService.collection(request, transaction.getCountry(), transaction.getCurrency());
                return transactionMapper.toTransactionResponse(response, transaction.getOperationAccount(), transaction.getTransactionId(), transaction.getOperatorTransactionId(), transaction.getOperator(), TransactionOperation.PAYMENT, 200);

            }

        }

        // IF TRANSACTION IS OF GIVE_CHANGE TYPE
        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if (accountOperation.getEnvironment().equals(Environment.TEST)) {
                return makeTransactionTest(transaction, finalAmount, accountOperation);
            } else {
                transactionRepository.save(transaction);
            }

            DisbursementAirtelRequest request = transactionMapper.toDisbursementAirtelRequest(transaction, transaction.getCountry(), finalAmount);

//            eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.DEBIT));

            DisbursementResponse response = airtelService.disbursement(request, transaction.getCountry(), transaction.getCurrency());

            TransactionStatus status = response.getStatus().getIsSuccess() ? TransactionStatus.SUCCESS : TransactionStatus.FAILED;
            updateTransactionStatusV3(transaction.getOperatorTransactionId(), status);

            return transactionMapper.toTransactionResponse(response, transaction.getOperationAccount(), transaction.getTransactionId(), transaction.getOperatorTransactionId(), transaction.getOperator(), TransactionOperation.GIVE_CHANGE, response.getStatus().getIsSuccess() ? 200 : 400);
        }

        throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED, String.format(ErrorEnum.UNPROCESSABLE_OPERATION.getMessage(), transaction.getOperation(), transaction.getOperator()));
    }

    private boolean canProceedTransactionForCustomer(Operator operator, String country, String currency, String customerPhone) {
        if (operator.equals(Operator.AIRTEL_MONEY)) {
            return checkAirtelKyc(customerPhone, country, currency);
        }

        if (operator.equals(Operator.MOOV_MONEY)) {
            String requestReference = Helper.generateUniqueRequestReference(helper.getNextValTransactionSeq());
            return checkMoovKyc(customerPhone, requestReference);
        }

        return false;
    }

    private boolean checkAirtelKyc(String customerPhone, String country, String currency) {
        KYCInternalResponse kycResponse = kycService.getAirtelKyc(customerPhone, country, currency);

        if (kycResponse.getIsPinSet().equals(Boolean.FALSE)) {
            throw new UnprocessableOperationException(ErrorEnum.CUSTOMER_PIN_NOT_SET);
        }
        checkCustomerPhoneStatus(kycResponse);

        return !kycResponse.getIsBlocked() && kycResponse.getPhoneNumber().equals(customerPhone);
    }

    private boolean checkMoovKyc(String customerPhoneNumber, String requestReference) {
        KYCInternalResponse response = kycService.getMoovKyc(customerPhoneNumber, requestReference);
        checkCustomerPhoneStatus(response);

        return !response.getIsBlocked() && response.getPhoneNumber().equals(customerPhoneNumber);
    }


    private void checkCustomerPhoneStatus(KYCInternalResponse kyc) {
        if (kyc.getIsBlocked().equals(Boolean.TRUE)) {
            throw new UnprocessableOperationException(ErrorEnum.CUSTOMER_BLOCKED);
        }
    }

    private void updateAccountBalance(AbstractTransaction transaction, TransactionStatus status) {

        TransactionWebService.updateAccountBalance(transaction, status, accountOperationService);
    }

    private TransactionInstantResponse makeTransactionTest(AbstractTransaction transaction, Double finalAmount, AccountOperation accountOperation) {
        TransactionTest transactionTest = transactionTestService.toTransactionTest(transaction, accountOperation);

        TransactionTest saved = transactionTestService.makeTransactionTest(transactionTest, finalAmount, null);
        updateBalanceFromTransaction(saved, saved.getStatus());

        if (saved.getOperation().equals(TransactionOperation.PAYMENT)) {
            CompletableFuture<CallbackResponse> callbackFuture = callbackService.sendTestCallback(transactionTest);


            callbackFuture.thenAccept(callbackResponse -> {
                String sms = Helper.getTransactionTestMessage(saved, accountOperation);
                transactionTestService.updateSmsAndMerchantResponseCode(saved.getId(), sms, callbackResponse == null ? 0 : callbackResponse.getResponseCode());
            });
        }

        return transactionTestService.toResponse(saved);
    }

    public void updateMerchantCallbackResponse(CallbackResponse callbackResponse) {
        log.info("### TransactionService.updateMerchantCallbackResponse({})", callbackResponse);

        Optional<TransactionTest> transactionTest = transactionTestService.findByTransactionId(callbackResponse.getTransactionId());

        transactionTest.ifPresent(test -> transactionTestService.updateMerchantCallbackResponseCode(test, callbackResponse.getResponseCode()));
        if (transactionTest.isEmpty())
            log.info("### TransactionService.updateMerchantCallbackResponse: TransactionTest not found");
    }

    public boolean proceedIfCallbackHasAlreadySent(AbstractTransaction transaction, TransactionStatus status) {
        log.info("#### TransactionService.proceedIfCallbackHasAlreadySent");
        if (transaction.getStatus().equals(TransactionStatus.FAILED) && status.equals(TransactionStatus.SUCCESS)) {
            transaction.setStatus(status);
            AbstractTransaction transToSendCallback = null;

            if (transaction instanceof TransactionFinal trans)
                transToSendCallback = transactionFinalRepository.save(trans);

            if (transaction instanceof Transaction trans)
                transToSendCallback = transactionRepository.save(trans);

            if (transToSendCallback != null) {
                updateBalanceFromTransaction(transToSendCallback, status);
                CompletableFuture<CallbackResponse> completableFuture = callbackService.sendCallBack(transToSendCallback, transToSendCallback.getAccountOperation().getMerchant().getId(), transToSendCallback.getOperatorTransactionId());
                completableFuture.thenAccept(callbackResponse -> {
                    transaction.setMerchantResponseCode(callbackResponse == null ? 0 : callbackResponse.getResponseCode());
                });

                if (transaction instanceof TransactionFinal trans)
                    transactionFinalRepository.save(trans);

                if (transaction instanceof Transaction trans)
                    transactionRepository.save(trans);
            }

            log.info("### Callback has already sent ####");

            return true;
        }

        if (transaction.getStatus().equals(TransactionStatus.SUCCESS) && status.equals(TransactionStatus.FAILED)) {
            // TODO : Implement send alert by email or WhatsApp
            log.info("### Callback has already sent ####");
            return true;
        }

        return false;
    }

    @Transactional
    public void updateTransactionV2(String referenceId, TransactionStatus status, String updatedBy, String operatorReferenceId) {
        AbstractTransaction transaction = null;
        AccountOperation accountOperation;


        Optional<Transaction> optionalTransaction = transactionRepository.findByOperatorTransactionId(referenceId);
        if (optionalTransaction.isPresent()) {
            log.info("### TransactionService.updateTransactionV2: Transaction found in Transaction table");
            transaction = optionalTransaction.get();

            if (proceedIfCallbackHasAlreadySent(transaction, status)) return;

            Transaction updated = (Transaction) transactionMapper.updateTransactionStatus(transaction, status, updatedBy);

            accountOperation = accountOperationService.getOneByCode(optionalTransaction.get().getOperationAccount());
            updateBalanceFromTransaction(updated, status);

            TransactionFinal transactionFinal = null;

            if (status.equals(TransactionStatus.SUCCESS)) {
                log.info("Transaction successful, moving to TransactionFinal table for ID: {}", updated.getOperatorTransactionId());

                transactionFinal = transactionMapper.toTransactionFinal(updated);
                transactionFinalRepository.save(transactionFinal);
                transactionRepository.deleteById(updated.getId());
            } else {
                log.info("Transaction not successful, updating current record for ID: {}", updated.getId());
                transactionRepository.save(updated);
            }

            if (updated.getOperation().equals(TransactionOperation.PAYMENT)) {
                CompletableFuture<CallbackResponse> completableFuture = callbackService.sendCallBack(transactionFinal != null ? transactionFinal : updated, accountOperation.getMerchant().getId(), operatorReferenceId);
                completableFuture.thenAccept(callbackResponse -> {
                    try {
                        log.info("Updating balance for transaction: {}", updated.getOperatorTransactionId());
                        updated.setMerchantResponseCode(callbackResponse == null ? 0 : callbackResponse.getResponseCode());
                    } catch (Exception e) {
                        log.error("Error occurred while processing the transaction: {}", updated.getId(), e);
                    }
                });
            }

            return;
        }


        Optional<TransactionTest> optionalTransactionTest = transactionTestService.findByOperationTransactionId(referenceId);
        if (optionalTransactionTest.isPresent()) {
            log.info("### TransactionService.updateTransactionV2: Transaction found in TransactionTest table");
            transaction = optionalTransactionTest.get();

            if (proceedIfCallbackHasAlreadySent(transaction, status)) return;

            TransactionTest updated = (TransactionTest) transactionMapper.updateTransactionStatus(optionalTransactionTest.get(), status, updatedBy);

            accountOperation = accountOperationService.getOneByCode(optionalTransactionTest.get().getOperationAccount());

            transactionTestService.save(updated);
            updateBalanceFromTransaction(transaction, status);

            if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
                callbackService.sendCallBack(transaction, accountOperation.getMerchant().getId(), operatorReferenceId);
            }
        }

        log.error("### TransactionService.updateTransactionV2() ### ERROR : Transaction {} not found ####", referenceId);
    }

    private void updateTransactionStatusV3(String transactionId, TransactionStatus status) {
        AbstractTransaction transaction = null;

        Optional<Transaction> optionalTransaction = transactionRepository.findByOperatorTransactionId(transactionId);

        if (optionalTransaction.isPresent()) {
            log.info("### TransactionService.updateTransactionV3: Transaction found in Transaction table");
            transaction = optionalTransaction.get();

            Transaction updated = (Transaction) transactionMapper.updateTransactionStatus(transaction, status, "INSTANT");

            TransactionFinal transactionFinal;
            if (status.equals(TransactionStatus.SUCCESS)) {
                log.info("Transaction successful, moving to TransactionFinal table for ID: {}", updated.getOperatorTransactionId());

                transactionFinal = transactionMapper.toTransactionFinal(updated);
                transactionFinalRepository.save(transactionFinal);
                transactionRepository.deleteById(updated.getId());
            } else {
                log.info("Transaction not successful, updating current record for ID: {}", updated.getId());
//                eventPublisher.publishEvent(new UpdateBalanceEvent(this, transaction.getAccountOperation(), transaction.getAmountReversed(), Sens.CREDIT));
                transactionRepository.save(updated);
            }
        }

    }

    private void updateBalanceFromTransaction(AbstractTransaction transaction, TransactionStatus status) {
        log.info("#### TransactionService.updateBalanceFromTransaction({})", status);
        if (transaction.isMerchantFinalTransaction()) return;

        if (status.equals(TransactionStatus.SUCCESS)) {
            Sens sens = null;

            if (transaction.getOperation().equals(TransactionOperation.PAYMENT)) {
                sens = Sens.CREDIT;
            } else if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
                sens = Sens.DEBIT;
            }

            log.info("TS current balance {}, {}", transaction.getAccountOperation().getBalance(), transaction.getAmountReversed());
            accountOperationService.updateBalance(transaction.getOperationAccount(), transaction.getAmountReversed(), sens);
            log.info("TS balance after payment {}", transaction.getAccountOperation().getBalance());
        }
    }


}
