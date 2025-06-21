package pro.bakoai.apipvittransaction.http.services.v2;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacInstantResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacTransactionRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.KycRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.KycResponse;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;

@Slf4j
@Service
public class GimacService {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GimacService(RestClient.Builder restClient, ObjectMapper objectMapper, ApplicationProperties properties, RequestInterceptor requestInterceptor) {
        this.objectMapper = objectMapper;
        this.restClient = restClient
                .baseUrl(properties.getGimacBasePath())
                .requestInterceptor(requestInterceptor)
                .build();
    }

    public KycResponse kyc(KycRequest request) {
        return restClient.post()
                .uri("/account/info")
                .body(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (requestHttp, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(KycResponse.class);
    }

    public GimacInstantResponse sendTransaction(GimacTransactionRequest request, String identifierType, TransactionOperation operation) {
        String uri = "/payment";

        if (operation.equals(TransactionOperation.GIVE_CHANGE)) {
            if (identifierType.equals("ACCOUNT")) {
                uri = "/transfer/account-to-account";
            } else {
                uri = "/transfer/account-to-wallet";
            }
        }

        return restClient.post()
                .uri(uri)
                .body(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (requestHttp, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(GimacInstantResponse.class);
    }
}
