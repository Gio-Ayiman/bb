package pro.bakoai.apipvittransaction.services;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.GimacProperties;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AccountOperation;
import pro.bakoai.apipvittransaction.entities.QrTransaction;
import pro.bakoai.apipvittransaction.repositories.QrTransactionRepository;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Hashtable;

@Slf4j
@Service
@RequiredArgsConstructor
public class QrCodeService {

    private final GimacProperties gimacProperties;
    private final AccountOperationService accountOperationService;
    private final QrTransactionRepository qrTransactionRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public GimacEmvQrBuilder basicQr(boolean isDynamic, String accountOperationAlias) {
        return new GimacEmvQrBuilder()
                .withPayloadFormatIndicator()
                .withPointOfInitiationMethod(isDynamic)
                .withMerchantAccountInfo(gimacProperties.getBakoaiId(), gimacProperties.getBakoaiWalletId(), gimacProperties.getBakoaiAcquirerId())
                .withMerchantCategoryCode(gimacProperties.getMerchantCategoryCode())
                .withTransactionCurrency("950")
                .withCountryCode("GA")
                .withMerchantName(gimacProperties.getMerchantName())
                .withMerchantCity("LIBREVILLE")
                .withAdditionalData("06", accountOperationAlias)
                .withGimacPayData(gimacProperties.getBakoaiId(), "merchant_purchase", gimacProperties.getCallbackUrl());
    }

    public String staticPayload(String accountOperationCode) {
        // resolve conflicts
        AccountOperation accountOperation = accountOperationService.getOneByCode(accountOperationCode);

        return basicQr(false, accountOperation.getAlias()).build();
    }

    public byte[] staticQrImage(String accountOperationCode) {
        String payload = staticPayload(accountOperationCode);

        try {
            return generatePngQr(payload, 300);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du QR Code", e);
        }
    }

    public Object dynamicPayload(String accountOperationCode, Long amount, String acceptHeader) {
        log.info("generate dynamic qr code for account operation {} and amount {}", accountOperationCode, amount);

        AccountOperation accountOperation = accountOperationService.getOneByCode(accountOperationCode);
        String transactionId = Helper.generateQrTransactionReference(entityManager);

        QrTransaction qrTransaction = QrTransaction.builder()
                .amount(amount)
                .accountOperation(accountOperation)
                .operatorTransactionId(transactionId)
                .build();

        qrTransactionRepository.save(qrTransaction);

        String payload = basicQr(true, accountOperation.getAlias())
                .withTransactionAmount(amount.toString())
                .withAdditionalData("05", transactionId)
                .build();


        if (acceptHeader.contains(MediaType.IMAGE_PNG_VALUE)) {
            try {
                return generatePngQr(payload, 300);
            } catch (Exception e) {
                throw new RuntimeException("Erreur lors de la génération du QR Code", e);
            }
        }


        return payload;
    }

    public static byte[] generatePngQr(String payload, int size) throws Exception {
        Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());

        BitMatrix matrix = new MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }




}
