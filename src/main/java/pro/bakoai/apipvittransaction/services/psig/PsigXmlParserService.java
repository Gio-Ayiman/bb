package pro.bakoai.apipvittransaction.services.psig;

import jakarta.transaction.Transactional;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pro.bakoai.apipvittransaction.entities.PsigProcess;
import pro.bakoai.apipvittransaction.entities.request.PesigXml;
import pro.bakoai.apipvittransaction.entities.request.PsigRecord;
import pro.bakoai.apipvittransaction.repositories.PsigProcessRepository;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PsigXmlParserService {

    private final PsigProcessRepository psigProcessRepository;

    @Transactional
    public void parseAndSave(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            JAXBContext jaxbContext = JAXBContext.newInstance(PesigXml.class);
            Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
            PesigXml document = (PesigXml) unmarshaller.unmarshal(is);

            List<PsigRecord> records = document.getBody().getAssociation().getTransactions();
            for (PsigRecord record : records) {
                PsigProcess entity = new PsigProcess();

                entity.setTc(record.getTc());
                entity.setAcquirerBusinessId(record.getAcquirerBusinessID());
                entity.setIssuerBusinessId(record.getIssuerBusinessID());
                entity.setIssuerBin(record.getIssuerBIN());
                entity.setAcquirerBin(record.getAcquirerBIN());
                entity.setCentralProcessingDate(record.getCentralProcessingDate());
                entity.setAcquirerReferenceNumber(record.getAcquirerReferenceNumber());
                entity.setMerchantName(record.getMerchantName());
                entity.setMerchantCity(record.getMerchantCity());
                entity.setMerchantCountryCode(record.getMerchantCountryCode());
                entity.setMerchantCategoryCode(record.getMerchantCategoryCode());
                entity.setMerchantZipOrPostalCode(record.getMerchantZipOrPostalCode());
                entity.setMerchantStateProvinceCode(record.getMerchantStateProvinceCode());
                entity.setMerchantTelephoneNumber(record.getMerchantTelephoneNumber());
                entity.setMerchantUrl(record.getMerchantURL());
                entity.setMerchantEmailAddress(record.getMerchantEmailAddress());
                entity.setCardAcceptorId(record.getCardAcceptorID());
                entity.setTerminalId(record.getTerminalID());
                entity.setAccountNumber(record.getAccountNumber());
                entity.setExpirationDate(record.getExpirationDate());
                entity.setDestinationAmount(safeBigDecimal(record.getDestinationAmount()));
                entity.setDestinationCurrencyCode(record.getDestinationCurrencyCode());
                entity.setSourceAmount(safeBigDecimal(record.getSourceAmount()));
                entity.setSourceCurrencyCode(record.getSourceCurrencyCode());
                entity.setAuthorizationCharacteristicsIndicator(record.getAuthorizationCharacteristicsIndicator());
                entity.setPosTerminalCapability(record.getPosTerminalCapability());
                entity.setCardholderIdMethod(record.getCardholderIDMethod());
                entity.setPosEntryMode(record.getPosEntryMode());
                entity.setMotoIndicator(record.getMotoIndicator());
                entity.setAuthorizationSourceCode(record.getAuthorizationSourceCode());
                entity.setAccountSelection(record.getAccountSelection());
                entity.setChipConditionCode(record.getChipConditionCode());
                entity.setPurchaseDate(record.getPurchaseDate());
                entity.setTimeOfPurchase(record.getTimeOfPurchase());
                entity.setRetrievalReferenceNumber(record.getRetrievalReferenceNumber());
                entity.setAuthorizedAmount(safeBigDecimal(record.getAuthorizedAmount()));
                entity.setAuthorizationCurrencyCode(record.getAuthorizationCurrencyCode());
                entity.setAuthorizationCode(record.getAuthorizationCode());
                entity.setAuthorizationResponseCode(record.getAuthorizationResponseCode());
                entity.setReimbursementFee(safeBigDecimal(record.getReimbursementFee()));
                entity.setReimbursementCurrencyCode(record.getReimbursementCurrencyCode());
                entity.setInterchangeFeeAmount(safeBigDecimal(record.getInterchangeFeeAmount()));
                entity.setInterchangeCurrencyCode(record.getInterchangeCurrencyCode());
                entity.setSourceExchangeRate(safeBigDecimal(record.getSourceCurrencyExchangeRate()));
                entity.setDestinationExchangeRate(safeBigDecimal(record.getDestinationCurrencyExchangeRate()));
                entity.setNationalTax(safeBigDecimal(record.getNationalTax()));
                entity.setNationalTaxCurrencyCode(record.getNationalTaxCurrencyCode());
                entity.setRegionalTax(safeBigDecimal(record.getRegionalTax()));
                entity.setRegionalTaxCurrencyCode(record.getRegionalTaxCurrencyCode());
                entity.setMerchantVatNumber(record.getMerchantVATRegistrationNumber());
                entity.setCustomerVatNumber(record.getCustomerVATRegistrationNumber());
                entity.setChargebackReasonCode(record.getChargebackReasonCode());
                entity.setMemberMessageText(record.getMemberMessageText());
                entity.setDocumentationIndicator(record.getDocumentationIndicator());
                entity.setVoucherCode(record.getVoucherCode());

                psigProcessRepository.save(entity);
            }

        } catch (Exception e) {
            log.error("Erreur lors du parsing du fichier PSIG : {}", e.getMessage(), e);
            throw new RuntimeException("Erreur lors du parsing du fichier PSIG", e);
        }
    }

    private BigDecimal safeBigDecimal(String value) {
        try {
            return value != null && !value.isBlank() ? new BigDecimal(value) : null;
        } catch (NumberFormatException e) {
            log.warn("Valeur numérique invalide : {}", value);
            return null;
        }
    }
}
