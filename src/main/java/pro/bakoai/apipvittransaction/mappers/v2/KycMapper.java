package pro.bakoai.apipvittransaction.mappers.v2;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.KycResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacAccount;
import pro.bakoai.apipvittransaction.entities.request.v2.KycRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.KycResponseV2;
import pro.bakoai.apipvittransaction.enums.OperatorType;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class KycMapper {

    public KycRequest map(OperatorType type, String identifier, String participantCode, String reference) {

        return KycRequest.builder()
                .transactionDate(Instant.now().toEpochMilli())
                .wallet(OperatorType.WALLET.equals(type) ? identifier : null)
                .accounts(OperatorType.ACCOUNT.equals(type) ? List.of(GimacAccount.builder()
                                .identifier(identifier)
                                .type(OperatorType.ACCOUNT.getCode())
                        .build()) : null)
                .reference(reference)
                .participantCode(participantCode)
                .build();
    }

    public KycResponseV2 map(KycResponse response) {
        Map<String, Object> map = new HashMap<>();

        map.put("firstname", response.getFullName());

        return KycResponseV2.builder()
                .data(map)
                .build();
    }

    public KycResponseV2 to(KycResponseV2 response) {
        return KycResponseV2.builder()
                .data(response.getData())
                .status(null)
                .build();
    }

    public KycResponseV2 fakeData(String identifier) {
        Map<String, Object> data = new HashMap<>();

        data.put("fullName","John Doe");
        data.put("identifier", identifier);

        return KycResponseV2.builder()
                .data(data)
                .status(null)
                .build();
    }
}
