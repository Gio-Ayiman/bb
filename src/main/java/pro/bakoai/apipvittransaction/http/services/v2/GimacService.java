package pro.bakoai.apipvittransaction.http.services.v2;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.StatusResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.*;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;

import java.util.List;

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

    public List<GimacStatusResponse> getStatus(GimacStatusRequest request) {
        return restClient.post()
                .uri("/status")
                .body(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (requestHttp, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(new ParameterizedTypeReference<>() {});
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
