package pro.bakoai.apipvittransaction.mappers.v2;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacAccount;
import pro.bakoai.apipvittransaction.entities.request.v2.KycRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.KycResponse;
import pro.bakoai.apipvittransaction.enums.OperatorType;

import java.time.Instant;
import java.util.List;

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

    public KycResponse to(KycResponse response) {
        return KycResponse.builder()
                .data(response.getData())
                .status(null)
                .build();
    }
}
