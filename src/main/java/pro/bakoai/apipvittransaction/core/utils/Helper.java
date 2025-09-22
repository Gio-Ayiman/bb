package pro.bakoai.apipvittransaction.core.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.config.AirtelFeeProperties;
import pro.bakoai.apipvittransaction.consts.Message;
import pro.bakoai.apipvittransaction.core.LogFile;
import pro.bakoai.apipvittransaction.core.exceptions.ErrorResponse;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.RepatriationAccountType;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.*;
import pro.bakoai.apipvittransaction.repositories.TransactionRepository;
import pro.bakoai.apipvittransaction.services.FeeScheduleService;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class Helper {
    private final TransactionRepository transactionRepository;
    private final FeeScheduleService feeScheduleService;
    private static final int DIX = 10;
    private static final int CENT = 100;
    private static final int MILLE = 1000;
    private static final int DIX_MILLE = 10000;
    private static final int CENT_MILLE = 100000;


    private static final List<String> MOOV_PREFIX_PHONE_NUMBERS = Arrays.asList(
            "24166", "24165", "24162", "24160", "066", "065", "062", "060"
    );

    private static final List<String> AIRTEL_PREFIX_PHONE_NUMBERS = Arrays.asList(
            "24174", "24176", "24177", "074", "076", "077"
    );


    public static Double feesCalculation(SuperFeeSchedule schedule, Double amount) {
        log.info("Calculating fees for {}", schedule);

        AtomicReference<Double> fees = new AtomicReference<>(0.0);

        if (isBetween(amount, schedule.getMin(), schedule.getMax())) {
            double fee = rateCalculation(amount, schedule.getVariablePart()) + schedule.getFixedPart();

            if (fee > schedule.getCap()) {
                fees.updateAndGet(v -> v + schedule.getCap());
            } else {
                fees.updateAndGet(v -> v + fee);
            }
        }

        return fees.get();
    }

    public static Double repatriationFeesCalculation(List<? extends RepatriationFeeSchedules> feeSchedules, Double amount) {
        feeSchedules.forEach(schedule -> log.info("{}", schedule));

        AtomicReference<Double> fees = new AtomicReference<>(0.0);

        feeSchedules.forEach(schedule -> {
            if (isBetween(amount, schedule.getMin(), schedule.getMax())) {
                double fee = rateCalculation(amount, schedule.getVariablePart()) + schedule.getFixedPart();

                if (fee > schedule.getCap()) {
                    fees.updateAndGet(v -> v + schedule.getCap());
                } else {
                    fees.updateAndGet(v -> v + fee);
                }
            }
        });

        return fees.get();
    }

    public static boolean isBetween(Double amount, Double min, Double max) {
        return (amount >= min && amount <= max);
    }

    public static Double rateCalculation(Double amount, Double rate) {
        log.info("rate {}", rate);
        return (amount * rate) / 100;
    }

    public static String generateUniqueTransRef(String codeTransaction, Long number) {
        LocalDate now = LocalDate.now();
        String ref = generateRef(number);

        return codeTransaction
                .concat(DateUtils.toLocalDateOfPattern(now, DateTimeFormatterPattern.ddMMYY))
                .concat(ref);
    }

    public static String generateMillisecondRef(String codeTransaction) {
        return codeTransaction.concat(String.valueOf(Instant.now().toEpochMilli()));
    }

    public static String generateUniqueRequestReference(Long number) {
        LocalDate now = LocalDate.now();
        String ref = generateRef(number);

        return Const.REF_CODE
                .concat(DateUtils.toLocalDateOfPattern(now, DateTimeFormatterPattern.ddMMYY))
                .concat(ref);
    }

    public static String generateUniqueTransUrlRef(String accountOperationCode, Long number) {
        LocalDate now = LocalDate.now();
        String ref = generateRef(number);

        return accountOperationCode
                .concat(DateUtils.toLocalDateOfPattern(now, DateTimeFormatterPattern.ddMMYY))
                .concat(ref);
    }

    public static Long getSequenceNextVal(EntityManager entityManager, String sequenceName) {
        return (Long) entityManager.createNativeQuery("SELECT NEXTVAL(:sequenceName)")
                .setParameter("sequenceName", sequenceName)
                .getSingleResult();
    }


    public static Double getCurrentAccountBalance(EntityManager entityManager, AccountOperation accountOperation) {
        Double sumSuccessPaymentUnchecked = sumSuccessUncheckedPayment(entityManager, accountOperation);
        Double sumUnchecked = sumDebitUnchecked(entityManager, accountOperation);
        Double sumUncheckedRepatriation = sumRepatriationUnchecked(entityManager, accountOperation.getCode());

        log.info("sumUnchecked {}", sumUnchecked);
        log.info("sumSuccessPaymentUnchecked {}", sumSuccessPaymentUnchecked);
        log.info("sumUncheckedRepatriation {}", sumUncheckedRepatriation);

        return (accountOperation.getBalance() - sumUnchecked) + sumSuccessPaymentUnchecked - (sumUncheckedRepatriation);
    }

    private static Double sumSuccessUncheckedPayment(EntityManager entityManager, AccountOperation accountOperation) {
        String queryStr = "SELECT COALESCE(SUM(t.amountReversed), 0) " +
                "FROM Transaction t " +
                "WHERE t.accountOperation = :accountOperation " +
                "AND t.status = :status " +
                "AND t.operation = :operation " +
                "AND t.checked = :checked " +
                "AND t.merchantFinalTransaction = false";

        return (Double) entityManager.createQuery(queryStr)
                .setParameter("accountOperation", accountOperation)
                .setParameter("status", TransactionStatus.SUCCESS)
                .setParameter("operation", TransactionOperation.PAYMENT)
                .setParameter("checked", false)
                .getSingleResult();
    }

    private static Double sumDebitUnchecked(EntityManager entityManager, AccountOperation accountOperation) {
        String query = "SELECT COALESCE(SUM(t.amountReversed), 0) " +
                "FROM Transaction t " +
                "WHERE t.accountOperation = :accountOperation " +
                "AND t.status != 'FAILED' " +
                "AND t.checked = false " +
                "AND t.operation = 'GIVE_CHANGE' " +
                "AND t.merchantFinalTransaction = false";

        return (Double) entityManager.createQuery(query)
                .setParameter("accountOperation", accountOperation)
                .getSingleResult();
    }

    private static Double sumRepatriationUnchecked(EntityManager entityManager, String accountOperationCode) {
        String query = "SELECT COALESCE(SUM(r.amount), 0) " +
                "FROM RepatriationTransaction r " +
                "WHERE r.accountOperationCode = :accountOperationCode " +
                "AND r.status != 'FAILED' " +
                "AND r.checked = false";

        return (Double) entityManager.createQuery(query)
                .setParameter("accountOperationCode", accountOperationCode)
                .getSingleResult();
    }

    public static void resetSequence(EntityManager entityManager, SequenceName sequence, Long restartValue) {
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence must not be null");
        }

        String query = "ALTER SEQUENCE " + sequence.getValue() + " RESTART WITH " + restartValue;

        entityManager.createNativeQuery(query)
                .executeUpdate();
    }

    public static String generateComRef(Long number) {
        LocalDate now = LocalDate.now();
        String ref = generateRef(number);

        return Const.COMMISSION_REF_CODE
                .concat(DateUtils.toLocalDateOfPattern(now, DateTimeFormatterPattern.ddMMYY))
                .concat(ref);
    }

    public static String generateRef(Long number) {
        if (number < DIX) return "00000" + number;
        if (number < CENT) return "0000" + number;
        if (number < MILLE) return "000" + number;
        if (number < DIX_MILLE) return "00" + number;
        if (number < CENT_MILLE) return "0" + number;

        return String.valueOf(number);
    }


    public static String encodeBase64UrlSafe(String value) {
        return Base64.encodeBase64URLSafeString(value.getBytes());
    }

    public static String decodeBase64UrlSafe(String value) {
        return new String(Base64.decodeBase64(value));
    }

    public static String normalizeGabonPhoneNumber(String phoneNumber) {
        if (phoneNumber.startsWith("0")) {
            return "241" + phoneNumber.substring(1);
        } else if (!phoneNumber.startsWith("241")) {
            return "241" + phoneNumber;
        }

        return phoneNumber;
    }

    public static String denormalizeGabonPhoneNumber(String phoneNumber) {
        if (phoneNumber.startsWith("241")) {
            return "0" + phoneNumber.substring(3);
        }

        return phoneNumber;
    }


    public static Boolean isRepatriationAccountIsMerchant(EntityManager entityManager, AccountOperation accountOperation) {
        if (accountOperation.getRepatriationAccount() != null && accountOperation.getRepatriationAccount().isActive() && accountOperation.isAutoRepatriation())
            return accountOperation.getRepatriationAccount().getRepatriationAccountType().getName().equals(RepatriationAccountTypeName.MOOV_MERCHANT.getValue());

        return false;
    }

    public static String getPhoneNumberOfRepatriationAccountFromOperationAccount(AccountOperation accountOperation) {
        return accountOperation.getRepatriationAccount().getAccountNumber();
    }

    public static String getPhoneNumberOfRepatriationAccountFromOperationAccountForPhysicalRepatriation(AccountOperation accountOperation) {
        return accountOperation.getPhysicalRepatriationAccount().getAccountNumber();
    }

    public static String getTypeByRepatriationAccount(RepatriationAccount repatriationAccount) {
        if (repatriationAccount.getRepatriationAccountType().getName().equals(RepatriationAccountTypeName.MOOV_MERCHANT.getValue()) ||
                repatriationAccount.getRepatriationAccountType().getName().equals(RepatriationAccountTypeName.AIRTEL_MERCHANT.getValue()))
            return "B2B";
        return "B2C";
    }

    public static String getAirtelTypeTransaction(RepatriationAccountType repatriationAccountType) {
        if (repatriationAccountType.getName().equals(RepatriationAccountTypeName.AIRTEL_MERCHANT.getValue()) ||
                repatriationAccountType.getName().equals(RepatriationAccountTypeName.MOOV_MERCHANT))
            return "B2B";
        return "B2C";
    }

    public static String generateTransactionIdForAirtel(String transactionId, String nickname) {
        String newTransactionId = transactionId.concat(" ").concat("de").concat(" ").concat(nickname);

        return truncateString(newTransactionId, 25);
    }

    public static String truncateString(String input, int maxLength) {
        if (input.length() > maxLength) {
            return input.substring(0, maxLength);
        }

        return input;
    }

    public static String getTransactionIdentifiers(List<? extends AbstractTransaction> transactions) {
        return transactions.stream()
                .map(AbstractTransaction::getOperatorTransactionId)
                .collect(Collectors.joining(", "));
    }

    public static TransactionStatus fromGimacUpdateStatus(String status) {
        if (Objects.equals(status, "PENDING")) return TransactionStatus.PENDING;
        else if (Objects.equals(status, "ACCEPTED")) return TransactionStatus.SUCCESS;
        else if (Objects.equals(status, "REJECTED")) return TransactionStatus.FAILED;
        else if (Objects.equals(status, "CANCELED")) return TransactionStatus.CANCELED;
        else if (Objects.equals(status, "SUSPECTED")) return TransactionStatus.AMBIGUOUS;

        return TransactionStatus.AMBIGUOUS;
    }

    public static TransactionStatus fromGimacInstantStatus(String status) {
        if (Objects.equals(status, "PENDING")) return TransactionStatus.PENDING;
        else if (Objects.equals(status, "ACCEPTED")) return TransactionStatus.PENDING;
        else if (Objects.equals(status, "REJECTED")) return TransactionStatus.FAILED;
        else if (Objects.equals(status, "CANCELED")) return TransactionStatus.FAILED;
        else if (Objects.equals(status, "SUSPECTED")) return TransactionStatus.AMBIGUOUS;

        return TransactionStatus.AMBIGUOUS;
    }

    public static void checkActiveRepatriationAccount(AccountOperation accountOperation) {
        if (accountOperation.isAutoRepatriation()) {
            if (accountOperation.getPhysicalRepatriationAccount() != null && !accountOperation.getPhysicalRepatriationAccount().isActive()) {
                log.error("ERROR: physical repatriation account is not active");
                throw new UnprocessableOperationException(ErrorEnum.REPATRIATION_ACCOUNT_NOT_ACTIVE);
            }
        }
    }


    public Long getNextValTransactionSeq() {
        return transactionRepository.findNextTransactionRefSeq();
    }

    public String generateOperatorReferenceId(AbstractTransaction transaction) {
        Long nextValSeq = getNextValTransactionSeq();

        String codeTransaction = (transaction.getOperation()
                .equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) ? Const.PAYMENT_CODE
                : transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? Const.GIVE_CHANGE_CODE : "";

        return Helper.generateUniqueTransRef(codeTransaction, nextValSeq);
    }

    public static String generateOperatorReference(EntityManager entityManager, AbstractTransaction transaction) {
        Long nextVal = getSequenceNextVal(entityManager, SequenceName.TRANSACTION_REF_SEQ.getValue());

        String codeTransaction = (transaction.getOperation()
                .equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) ? Const.PAYMENT_CODE
                : transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? Const.GIVE_CHANGE_CODE : "";

        return generateUniqueTransRef(codeTransaction, nextVal);
    }

    public static String generateQrTransactionReference(EntityManager entityManager) {
        Long nextVal = getSequenceNextVal(entityManager, SequenceName.TRANSACTION_REF_SEQ.getValue());
        return generateUniqueTransRef(Const.QR_PAYMENT_CODE, nextVal);
    }

    public static String generateOperatorReferenceId(AbstractTransaction transaction, Long nextValSeq) {
        String codeTransaction = (transaction.getOperation()
                .equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) ? Const.PAYMENT_CODE
                : transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? Const.GIVE_CHANGE_CODE : "";

        return Helper.generateUniqueTransRef(codeTransaction, nextValSeq);
    }

    public Double calculateFees(AbstractTransaction transaction, AccountOperation accountOperation) {
        return 0.0;
    }

    public Double calculateOperatorFees(AbstractTransaction transaction) {
        return 0.0;
    }

    public Double calculateFees(AbstractTransaction transaction, AccountOperation accountOperation, Operator operator) {
        return 0.0;
    }

    public static Double calculateRoundedFees(Double fees) {
        return BigDecimal.valueOf(fees)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public Double calculateFinalAmount(AbstractTransaction transaction, Double fees) {
        return transaction.getCharge().equals(TransactionCharge.CUSTOMER) ?
                (transaction.getOperation().equals(TransactionOperation.PAYMENT) ? transaction.getAmount() + fees : transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE) ? transaction.getAmount() - fees : transaction.getAmount())
                : transaction.getAmount();
    }

    public Double getMinAmount(Operator operatorCode) {
        return feeScheduleService.getMin(operatorCode.name());
    }


    public static Operator getGabonRightOperator(String customerAccountNumber) {
        if (AIRTEL_PREFIX_PHONE_NUMBERS.stream().anyMatch(customerAccountNumber::startsWith)) {
            return Operator.AIRTEL_MONEY;
        } else if (MOOV_PREFIX_PHONE_NUMBERS.stream().anyMatch(customerAccountNumber::startsWith)) {
            return Operator.MOOV_MONEY;
        }

        return Operator.UNKNOWN;
    }

    public static int countLeadingR(String reference) {
        int count = 0;
        for (int i = 0; i < reference.length(); i++) {
            if (reference.charAt(i) == 'R') {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    public static String getTransactionTestMessage(TransactionTest saved, AccountOperation accountOperation) {
        String nickname = accountOperation.getMerchant().getNickname();

        if (saved.getStatus().equals(TransactionStatus.SUCCESS)) {
            if (saved.getOperation().equals(TransactionOperation.PAYMENT) || saved.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {
                return String.format(Message.SMS_PAYMENT, saved.getAmount(), saved.getTransactionId(), nickname, saved.getFees(), 0);
            } else {
                return String.format(Message.SMS_GIVE_CHANGE, saved.getAmount(), saved.getMsisdn(), accountOperation.getBalance());
            }
        } else {
            return "Transaction échouée";
        }
    }

    public static TransactionAmounts getTransactionAmount(AbstractTransaction transaction, Double fees, Double opFees) {
        TransactionCharge ownerCharge = transaction.getCharge();
        TransactionCharge opCharge = transaction.getOpCharge();


        Double amountReversed = 0.0;
        Double amountSentToOperator = transaction.getAmount();

        if (transaction.getApiSource().equals(ApiSource.GIMAC)) {
            amountReversed = transaction.getAmount() - (fees+opFees);

            return TransactionAmounts.builder()
                    .amountToReversed(amountReversed)
                    .amountSentToOperator(amountSentToOperator)
                    .build();
        }

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT) || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {

            // SI LE MARCHAND SUPPORTE TOUS LES FRAIS
            if (ownerCharge.equals(TransactionCharge.MERCHANT) && opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount() - (fees + opFees);
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY -> amountSentToOperator = transaction.getAmount() - opFees;
                    case MOOV_MONEY -> amountSentToOperator += 0;
                    // TODO a definir
                    case VISA_MASTERCARD -> amountSentToOperator += 0;
                }
            }


            // SI LE MARCHAND SUPPORTE UNIQUEMENT LES FRAIS PVIT
            if (ownerCharge.equals(TransactionCharge.MERCHANT) && !opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount() - fees;
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY -> amountSentToOperator += 0;
                    case MOOV_MONEY -> amountSentToOperator += 0;
                    // TODO a definir
                    case VISA_MASTERCARD -> amountSentToOperator += 0;
                }
            }

            // SI LE MARCHAND NE SUPPORTE AUCUN FRAIS
            if (!ownerCharge.equals(TransactionCharge.MERCHANT) && !opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount();
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY -> amountSentToOperator = transaction.getAmount() + fees;
                    case MOOV_MONEY -> amountSentToOperator += 0;
                    // TODO a definir
                    case VISA_MASTERCARD -> amountSentToOperator += 0;
                }
                ;
            }

            // SI LE MARCHAND SUPPORTE UNIQUEMENT LES FRAIS OPERATEURS
            if (!ownerCharge.equals(TransactionCharge.MERCHANT) && opCharge.equals(TransactionCharge.MERCHANT)) {
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY -> {
                        amountReversed = transaction.getAmount() - opFees;
                        amountSentToOperator = transaction.getAmount() + (fees - opFees);
                    }
                    case MOOV_MONEY -> {
                        amountReversed = transaction.getAmount();
                        amountSentToOperator += 0;
                    }
                    case VISA_MASTERCARD -> {
                        amountReversed = transaction.getAmount() - opFees;
                        //TODO a definir
                        amountSentToOperator += 0;
                    }
                }
            }

            return TransactionAmounts.builder()
                    .amountToReversed(amountReversed)
                    .amountSentToOperator(amountSentToOperator)
                    .build();
        }

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            // SI LE MARCHAND SUPPORTE TOUS LES FRAIS
            if (ownerCharge.equals(TransactionCharge.MERCHANT) && opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount() + (fees + opFees);
            }

            // SI LE MARCHAND SUPPORTE UNIQUEMENT LES FRAIS PVIT
            if (ownerCharge.equals(TransactionCharge.MERCHANT) && !opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount() + fees;
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY, VISA_MASTERCARD -> amountSentToOperator = transaction.getAmount() - opFees;
                    case MOOV_MONEY -> amountSentToOperator += 0;
                }
            }

            // SI LE MARCHAND NE SUPPORTE AUCUN FRAIS
            if (!ownerCharge.equals(TransactionCharge.MERCHANT) && !opCharge.equals(TransactionCharge.MERCHANT)) {
                amountReversed = transaction.getAmount();
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY, VISA_MASTERCARD ->
                            amountSentToOperator = transaction.getAmount() - (fees + opFees);
                    case MOOV_MONEY -> amountSentToOperator += 0;
                }
            }

            // SI LE MARCHAND SUPPORTE UNIQUEMENT LES FRAIS OPERATEURS
            if (!ownerCharge.equals(TransactionCharge.MERCHANT) && opCharge.equals(TransactionCharge.MERCHANT)) {
                switch (transaction.getOperator()) {
                    case AIRTEL_MONEY, VISA_MASTERCARD -> {
                        amountReversed = transaction.getAmount() + opFees;
                        amountSentToOperator = transaction.getAmount() - fees;
                    }
                    case MOOV_MONEY -> {
                        amountReversed = transaction.getAmount();
                        amountSentToOperator += 0;
                    }
                }
            }

            return TransactionAmounts.builder()
                    .amountToReversed(amountReversed)
                    .amountSentToOperator(amountSentToOperator)
                    .build();
        }

        throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);

    }

    public static void checkAccountBalance(AbstractTransaction transaction, AccountOperation accountOperation, Double fees, Double opFees, Double currentAccountBalance, EntityManager entityManager) {
        log.info("Current account balance {}", currentAccountBalance);
        log.info("transaction amount {}", transaction.getAmount());

        if (isRepatriationAccountIsMerchant(entityManager, accountOperation) || accountOperation.getCredentialsClientId() != null) return;

        if (transaction.getOperation().equals(TransactionOperation.GIVE_CHANGE)) {
            if ((transaction.getCharge().equals(TransactionCharge.CUSTOMER) && transaction.getOpCharge().equals(TransactionCharge.CUSTOMER)) && (transaction.getAmount() > currentAccountBalance)) {
                throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_INSUFFICIENT_BALANCE);
            }

            if ((transaction.getCharge().equals(TransactionCharge.CUSTOMER) && transaction.getOpCharge().equals(TransactionCharge.MERCHANT)) && ((transaction.getAmount() + opFees) > currentAccountBalance)) {
                throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_INSUFFICIENT_BALANCE);
            }

            if ((!transaction.getCharge().equals(TransactionCharge.CUSTOMER) && transaction.getOpCharge().equals(TransactionCharge.MERCHANT)) && ((transaction.getAmount() + fees + opFees) > currentAccountBalance)) {
                throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_INSUFFICIENT_BALANCE);
            }

            if ((!transaction.getCharge().equals(TransactionCharge.CUSTOMER) && transaction.getOpCharge().equals(TransactionCharge.CUSTOMER)) && ((transaction.getAmount() + fees) > currentAccountBalance)) {
                throw new UnprocessableOperationException(ErrorEnum.OPERATION_ACCOUNT_INSUFFICIENT_BALANCE);
            }
        }
    }

    public static TransactionStatus getStatusFromVisaResponseStatus(String status) {
        switch (status) {
            case "SUCCESSFUL" -> {
                return TransactionStatus.SUCCESS;
            }
            case "FAILED", "CANCELED" -> {
                return TransactionStatus.FAILED;
            }
            default -> {
                return TransactionStatus.AMBIGUOUS;
            }
        }
    }

    public static String formatCountryForAirtelRequest(String country) {
        if (country.equals("GABON")) return "GA";

        return country;
    }

    public static String formatCurrencyForAirtelRequest(String currency) {
        if (currency.equals("XAF")) return "CFA";

        return currency;
    }

    public static void checkMinAmount(Double amount, Double min) {
        log.info("### Helper.checkMinAmount({}, {})", amount, min);
        if (amount < min) throw new UnprocessableOperationException(ErrorEnum.TRANSACTION_AMOUNT_TOO_LOW);
    }


    public static void writeBalanceLog(String logContent) {
        processWriteFile(logContent, LogFile.BALANCE_LOG_FILE);
    }

    public static void writeSystemAccountBalanceLog(String logContent) {
        processWriteFile(logContent, LogFile.SYSTEM_ACCOUNT_BALANCE_LOG_FILE);
    }

    private static void processWriteFile(String logContent, LogFile logFile) {
        String filePath = getFilePath(logFile);
        log.debug("FILEPATH {}", filePath);
        Path file = Paths.get(filePath);

        try {
            if (!Files.exists(file.getParent())) {
                Files.createDirectories(file.getParent());
            }

            BufferedWriter writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            writer.append(logContent);
            writer.newLine();
            writer.close();
        } catch (Exception e) {
            throw new RuntimeException("Error while writing on balance log file => " + file.getFileName(), e);
        }
    }

    public static String formatBalanceLogContent(String accountOperationCode, String transactionIds, Double totalAmount, Sens sens, TransactionOperation operation) {
        return "[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")) + "] "
                + accountOperationCode + " | Transactions: " + transactionIds + " | Total Amount: " + totalAmount + " | " + sens + " | " + operation;
    }

    public static String getFilePath(LogFile logFile) {
        return logFile.getParentDir() + File.separator + logFile.getSubDir() + File.separator + logFile.getFilePrefix() + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("ddMMyy")) + "." + logFile.getExt();
    }

    public static RepatriationStatus repatriationStatusOf(TransactionStatus status) {
        if (status.equals(TransactionStatus.SUCCESS)) return RepatriationStatus.SUCCESS;
        else if (status.equals(TransactionStatus.FAILED)) return RepatriationStatus.FAILED;
        else return RepatriationStatus.AMBIGUOUS;
    }

    public static String decrypt(String encryptedData, String secretKey) {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        byte[] adjustedKey = new byte[32];

        System.arraycopy(keyBytes, 0, adjustedKey, 0, Math.min(keyBytes.length, 32));

        byte[] decodedData = java.util.Base64.getDecoder().decode(encryptedData);

        byte[] iv = new byte[12];
        System.arraycopy(decodedData, 0, iv, 0, 12);

        byte[] encryptedBytes = new byte[decodedData.length - 12];
        System.arraycopy(decodedData, 12, encryptedBytes, 0, encryptedBytes.length);

        try {
            SecretKeySpec keySpec = new SecretKeySpec(adjustedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Error while decrypting", e);
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }
    }


    public static TransactionAmounts calculateAirtelAmounts(
            AbstractTransaction transaction,
            Double pvitFees,               // CT
            AirtelFeeProperties properties // taux
    ) {
        Double montant = transaction.getAmount();
        Double ct = roundUp(pvitFees);
        Double tauxCA = properties.getCommissionFeeRate();
        System.out.println(tauxCA);

        TransactionCharge ownerCharge = transaction.getCharge();
        TransactionCharge opCharge = transaction.getOpCharge();

        Double push;
        Double ca;
        Double cpvit;
        Double montantMarchand;
        Double o = 0.0;

        if (ownerCharge == TransactionCharge.CUSTOMER && opCharge == TransactionCharge.CUSTOMER) {
            push = roundUp(montant + ct);
            o = push * tauxCA;
            ca = roundUp(push * tauxCA);
            cpvit = roundUp(ct - ca);
            montantMarchand = roundUp(montant);

        } else if (ownerCharge == TransactionCharge.MERCHANT && opCharge == TransactionCharge.MERCHANT) {
            push = roundUp(montant / 1.01);
            o = push * tauxCA;
            ca = roundUp(push * tauxCA);
            cpvit = roundUp(ct - ca);
            montantMarchand = roundUp(montant - ct - o);

        } else if (ownerCharge == TransactionCharge.CUSTOMER && opCharge == TransactionCharge.MERCHANT) {
            push = roundUp((montant + ct) / 1.01);
            o = push * tauxCA;
            ca = roundUp(push * tauxCA);
            cpvit = roundUp(ct - ca);
            montantMarchand = roundUp(montant - o);

        } else if (ownerCharge == TransactionCharge.MERCHANT && opCharge == TransactionCharge.CUSTOMER) {
            push = roundUp(montant);
            o = push * tauxCA;
            ca = roundUp(push * tauxCA);
            cpvit = roundUp(ct - ca);
            montantMarchand = roundUp(montant - ct);

        } else {
            throw new UnsupportedOperationException("Cas de facturation Airtel non supporté");
        }

        log.info("AIRTEL | M: {}, CT: {}, PUSH: {}, O: {}, CA ({}): {}, CPVIT: {}, MARCHAND: {}",
                montant, ct, push, o, tauxCA, ca, cpvit, montantMarchand);

        return TransactionAmounts.builder()
                .amountToReversed(montantMarchand)
                .amountSentToOperator(push)
                .cpvit(cpvit)
                .airtelOpFees(o)
                .build();
    }


    private static Double roundUp(Double value) {
//        return Math.ceil(value * 100.0) / 100.0;
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
//        return value;
    }


    public static TransactionAmounts getTransactionAmount(AbstractTransaction transaction, Double fees, Double opFees, AirtelFeeProperties properties) {

        if (transaction.getOperation().equals(TransactionOperation.PAYMENT)
                || transaction.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) {

            if (transaction.getOperator().equals(Operator.AIRTEL_MONEY)) {
                return calculateAirtelAmounts(transaction, fees, properties);
            }

            TransactionCharge ownerCharge = transaction.getCharge();
            TransactionCharge opCharge = transaction.getOpCharge();

            Double amountReversed = 0.0;
            Double amountSentToOperator = transaction.getAmount();

            if (ownerCharge == TransactionCharge.MERCHANT && opCharge == TransactionCharge.MERCHANT) {
                amountReversed = transaction.getAmount() - (fees + opFees);
            }

            if (ownerCharge == TransactionCharge.MERCHANT && opCharge != TransactionCharge.MERCHANT) {
                amountReversed = transaction.getAmount() - fees;
            }

            if (ownerCharge != TransactionCharge.MERCHANT && opCharge != TransactionCharge.MERCHANT) {
                amountReversed = transaction.getAmount();
                amountSentToOperator = transaction.getAmount() + fees;
            }

            if (ownerCharge != TransactionCharge.MERCHANT && opCharge == TransactionCharge.MERCHANT) {
                amountReversed = transaction.getAmount() - opFees;
                amountSentToOperator = transaction.getAmount() + (fees - opFees);
            }

            return TransactionAmounts.builder()
                    .amountToReversed(amountReversed)
                    .amountSentToOperator(amountSentToOperator)
                    .build();
        }

        throw new UnsupportedOperationException("Type d'opération non supporté.");
    }

    public static String removeAccPrefix(String input) {
        if (input != null && input.startsWith("ACC_")) {
            return input.substring(4);
        }
        return input;
    }

    public static String addAccPrefix(String input) {
        if (input != null && !input.startsWith("ACC_")) {
            return "ACC_" + input;
        }
        return input;
    }

    public static String removeUnderscore(String input) {
        if (input != null) {
            return input.replace("ACC_", "ACC");
        }
        return input;
    }

    public static String addUnderscoreAfterAcc(String input) {
        if (input != null && input.startsWith("ACC") && !input.startsWith("ACC_")) {
            return input.replaceFirst("ACC", "ACC_");
        }
        return input;
    }




    public static void throwRightError(ClientHttpResponse response, ObjectMapper objectMapper) {
        try {
            String body = IOUtils.toString(response.getBody(), StandardCharsets.UTF_8);
            log.info("Error => {} ", body);
            ErrorResponse errorResponse = objectMapper.readValue(body, ErrorResponse.class);
            throw new UnprocessableOperationException(errorResponse);
        } catch (IOException exception) {
            log.error("Error while parsing visaResponse body", exception);
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }
    }

    /*public static boolean isGimacAccountOperation(AccountOperation account) {
        if (account == null) return false;

        return
    }*/

}
