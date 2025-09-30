package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Const;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.KycResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.KycRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.KycResponseV2;
import pro.bakoai.apipvittransaction.enums.OperatorType;
import pro.bakoai.apipvittransaction.http.services.v2.GimacService;
import pro.bakoai.apipvittransaction.mappers.v2.KycMapper;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class KycServiceV2 {
    private final KycMapper kycMapper;
    private final GimacService gimacService;

    public KycResponseV2 getKyc(OperatorType type, String identifier, String participantCode, boolean isTestMode) {
        log.info("getKyc({}, {}, {})", type, identifier, participantCode);

        if(isTestMode) return kycMapper.fakeData(identifier);


        String reference = Helper.generateMillisecondRef(Const.KYC);

        KycRequest request = kycMapper.map(type, identifier, participantCode, reference);
        KycResponseV2 response = gimacService.kyc(request);

        if (!Objects.equals(response.getStatus(), "PENDING")) {
            throw new UnprocessableOperationException(ErrorEnum.ACCOUNT_INFORMATION_UNAVAILABLE);
        }

        return kycMapper.to(response);
    }

    public KycResponseV2 mapToV2(KycResponse response) {
        return kycMapper.map(response);
    }

}
