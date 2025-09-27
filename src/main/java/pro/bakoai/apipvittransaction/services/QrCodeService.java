package pro.bakoai.apipvittransaction.services;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.GimacProperties;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.Merchant;
import pro.bakoai.apipvittransaction.entities.QrTransaction;
import pro.bakoai.apipvittransaction.entities.Terminal;
import pro.bakoai.apipvittransaction.entities.dtos.TerminalResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.QrCodeResponse;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.repositories.QrTransactionRepository;
import pro.bakoai.apipvittransaction.repositories.TerminalRepository;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class QrCodeService {

    private final GimacProperties gimacProperties;
    private final CommonTransactionService commonTransactionService;
    private final QrTransactionRepository qrTransactionRepository;
    private final TerminalRepository terminalRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public GimacEmvQrBuilder basicQr(boolean isDynamic, String accountOperationAlias, String merchantName, String country, String city, String reference) {
        return new GimacEmvQrBuilder()
                .withPayloadFormatIndicator()
                .withPointOfInitiationMethod(isDynamic)
                .withMerchantAccountInfo(gimacProperties.getBakoaiId(), gimacProperties.getBakoaiAcquirerId(), accountOperationAlias)
                .withMerchantCategoryCode(gimacProperties.getMerchantCategoryCode())
                .withTransactionCurrency("950")
                .withCountryCode(country)
                .withMerchantName(merchantName)
                .withMerchantCity(city.toUpperCase())
                .withGimacPayData(gimacProperties.getBakoaiId(), "merchant_purchase", gimacProperties.getCallbackUrl(), "4", "0", "2", reference);
    }

    public String staticPayload(String accountOperationCode) {
        AccountOperation accountOperation = commonTransactionService.getAccountByCode(accountOperationCode);
        Merchant merchant = accountOperation.getMerchant();

        return basicQr(false, accountOperation.getAlias(), merchant.getNickname(), merchant.getCity().getCountry().getIsCode(), accountOperation.getCity().getName(), null).build();
    }

    public Object staticQr(String accountOperationCode, String terminalId, TransactionOperation operation, String callbackUrlCode, String acceptHeader, String label) {
        AccountOperation accountOperation = commonTransactionService.getAccountByCode(accountOperationCode);
        checkAccountTest(accountOperation);
        Optional<QrTransaction> existingOpt =
                qrTransactionRepository.findByAccountOperation_CodeAndDynamicFalseAndTerminalId(accountOperationCode, terminalId);

        String payload = staticPayload(accountOperationCode);

        if (existingOpt.isEmpty()) {
            Terminal terminalToCreate = Terminal.builder()
                    .label(label == null ? terminalId : label)
                    .code(terminalId)
                    .build();

            terminalToCreate = terminalRepository.save(terminalToCreate);

            QrTransaction toCreate = QrTransaction.builder()
                    .accountOperation(accountOperation)
                    .operation(operation)
                    .terminalId(terminalId)
                    .callbackUrlCode(callbackUrlCode)
                    .dynamic(false)
                    .terminal(terminalToCreate)
                    .build();
            qrTransactionRepository.save(toCreate);

            terminalToCreate.setQrCode(toCreate);
            terminalRepository.save(terminalToCreate);
        }


        if (acceptHeader.contains(MediaType.IMAGE_PNG_VALUE)) {
            try {
                return generatePngQr(payload, 300, 1);
            } catch (Exception e) {
                throw new RuntimeException("Erreur lors de la génération du QR Code", e);
            }
        }

        return QrCodeResponse.builder()
                .status(TransactionStatus.SUCCESS.name())
                .data(payload)
                .build();
    }

    public Object dynamic(String accountOperationCode, Long amount, String acceptHeader, String callbackUrlCode, TransactionOperation operation, String reference, String terminalId) {
        log.info("generate dynamic qr code for account operation {} and amount {}", accountOperationCode, amount);

        commonTransactionService.checkTransactionReference(reference, accountOperationCode, operation);

        AccountOperation accountOperation = commonTransactionService.getAccountByCode(accountOperationCode);
        checkAccountTest(accountOperation);

        String transactionId = Helper.generateQrTransactionReference(entityManager);
        Merchant merchant = accountOperation.getMerchant();

        Timestamp expirationDate = Timestamp.from(
                Instant.now().plus(gimacProperties.getTransactionExpirationDate(), ChronoUnit.MINUTES)
        );

        QrTransaction qrTransaction = QrTransaction.builder()
                .amount(amount)
                .accountOperation(accountOperation)
                .operatorTransactionId(transactionId)
                .reference(reference)
                .callbackUrlCode(callbackUrlCode)
                .operation(operation)
                .terminalId(terminalId)
                .dynamic(true)
                .expirationDate(expirationDate)
                .build();

        qrTransactionRepository.save(qrTransaction);

        String payload = basicQr(true, accountOperation.getAlias(), merchant.getNickname(), merchant.getCity().getCountry().getIsCode(), accountOperation.getCity().getName(), transactionId)
                .withTransactionAmount(amount.toString())
                .build();


        if (acceptHeader.contains(MediaType.IMAGE_PNG_VALUE)) {
            try {
                return generatePngQr(payload, 300, 1);
            } catch (Exception e) {
                throw new RuntimeException("Erreur lors de la génération du QR Code", e);
            }
        }


        return QrCodeResponse.builder()
                .status(TransactionStatus.SUCCESS.name())
                .reference(transactionId)
                .merchantReferenceId(reference)
                .data(payload)
                .build();
    }

    public static byte[] generatePngQr(String payload, int size, int defaultPadding) throws Exception {
        Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        hints.put(EncodeHintType.MARGIN, defaultPadding);

        BitMatrix matrix = new MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints);

        int[] rect = matrix.getEnclosingRectangle();
        if (rect != null) {
            BitMatrix cropped = new BitMatrix(rect[2], rect[3]);
            for (int y = 0; y < rect[3]; y++) {
                for (int x = 0; x < rect[2]; x++) {
                    if (matrix.get(x + rect[0], y + rect[1])) {
                        cropped.set(x, y);
                    }
                }
            }
            matrix = cropped;
        }

        BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }


    public List<TerminalResponse> getTerminals(String accountOperationCode) {
        List<QrTransaction> qrs = qrTransactionRepository.findAllByAccountOperation_CodeAndDynamicFalse(accountOperationCode);
        List<TerminalResponse> terminals = new ArrayList<>();

        for (QrTransaction qr : qrs) {
            TerminalResponse terminal = TerminalResponse.builder()
                    .code(qr.getTerminalId())
                    .label(qr.getTerminal().getLabel())
                    .transactionType(qr.getOperation().name())
                    .build();

            terminals.add(terminal);
        }

        return terminals;
    }

    public Object getTerminal(@NotBlank String terminalId, @NotBlank String accountOperationCode, int size, int padding, String acceptHeader) {
        Optional<QrTransaction> qr = qrTransactionRepository.findByAccountOperation_CodeAndDynamicFalseAndTerminalId(accountOperationCode, terminalId);

        if (acceptHeader.contains(MediaType.IMAGE_PNG_VALUE)) {
            try {
                return generatePngQr(staticPayload(accountOperationCode), size, padding);
            } catch (Exception e) {
                throw new RuntimeException("Erreur lors de la génération du QR Code", e);
            }
        }

        return qr.map(qrTransaction -> TerminalResponse.builder()
                .alias(qrTransaction.getAccountOperation().getAlias())
                .emv(staticPayload(accountOperationCode))
                .accountOperationCode(accountOperationCode)
                .transactionType(qrTransaction.getOperation().name())
                .build()).orElse(null);

    }

    private void checkAccountTest(AccountOperation accountOperation) {
        log.info("Check account test {}", accountOperation.getCode());

        if (accountOperation.getEnvironment().equals("TEST")) {
            log.info("Compte test");
            throw new UnprocessableOperationException(ErrorEnum.FEATURE_NOT_AVAILABLE);
        }
    }
}
