package pro.bakoai.apipvittransaction.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.NullEntityException;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.KYCInternalResponse;
import pro.bakoai.apipvittransaction.entities.KycResponse;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.SequenceName;
import pro.bakoai.apipvittransaction.http.entities.KYCMoovResponse;
import pro.bakoai.apipvittransaction.http.services.AirtelService;
import pro.bakoai.apipvittransaction.http.services.MoovService;
import pro.bakoai.apipvittransaction.http.services.PVitV1Service;
import pro.bakoai.apipvittransaction.mappers.KYCMapper;

import java.math.BigInteger;

@Service
@Slf4j
@RequiredArgsConstructor
public class KYCService {
    private final AirtelService airtelService;
    private final MoovService moovService;
    private final KYCMapper kycMapper;
    private final PVitV1Service pvitV1Service;

    @PersistenceContext
    private EntityManager entityManager;

    public KycResponse getKyc(String phoneNumber, boolean isTestMode) {
        log.info("### KYCService.getKyc({}) ###", phoneNumber);

        Operator operator = Helper.getGabonRightOperator(phoneNumber);

        if (isTestMode) {
            return kycMapper.toKycTestResponse(phoneNumber);
        }


        switch (operator) {
            case MOOV_MONEY -> {
                Long nextVal = Helper.getSequenceNextVal(entityManager, SequenceName.TRANSACTION_REF_SEQ.getValue());
                String reference = Helper.generateUniqueRequestReference(nextVal);
                return kycMapper.toKycResponse(getMoovKyc(Helper.normalizeGabonPhoneNumber(phoneNumber), reference));
            }
            case AIRTEL_MONEY -> {
//                return kycMapper.toKycResponse(getAirtelKyc(phoneNumber, "GABON", "XAF"));
                return pvitV1Kyc(Helper.denormalizeGabonPhoneNumber(phoneNumber));
            }

            default -> throw new UnprocessableOperationException(ErrorEnum.OPERATOR_FEATURE_NOT_IMPLEMENTED);
        }

    }

    private KycResponse pvitV1Kyc(String phoneNumber) {
        log.info("### KYCService.pvitV1Kyc({})", phoneNumber);

        return pvitV1Service.getAirtelKyc(phoneNumber);
    }

    public KYCInternalResponse getAirtelKyc(String msisdn, String country, String currency) {
        log.info("### KYCService.getAirtelKyc({}, {}, {})", msisdn, country, currency);

        if (msisdn == null || country == null || currency == null) {
            log.error("### ERROR. TransactionService.getKYC: msisdn, country or currency is null");
            throw new NullEntityException(String.class);
        }

        return airtelService.kyc(msisdn, country, currency);
    }


    public KYCInternalResponse getMoovKyc(String customerPhoneNumber, String requestReference) {
        log.info("### KYCService.getMoovKyc({}, {})", customerPhoneNumber, requestReference);

        if (customerPhoneNumber == null || requestReference == null) {
            log.error("### ERROR. TransactionService.getKYC: customerPhoneNumber or requestReference is null");
            throw new NullEntityException(String.class);
        }

        KYCMoovResponse response = moovService.getKyc(customerPhoneNumber, requestReference);

        return kycMapper.toKYCResponse(response);
    }
}
