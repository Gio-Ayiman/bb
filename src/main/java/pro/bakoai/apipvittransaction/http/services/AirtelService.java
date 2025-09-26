package pro.bakoai.apipvittransaction.http.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.KYCInternalResponse;
import pro.bakoai.apipvittransaction.entities.request.AirtelStatusWithCredentialsRequest;
import pro.bakoai.apipvittransaction.entities.request.CollectionAirtelRequest;
import pro.bakoai.apipvittransaction.entities.request.DisbursementAirtelRequest;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.entities.AirtelStatusResponse;
import pro.bakoai.apipvittransaction.http.entities.CollectionResponse;
import pro.bakoai.apipvittransaction.http.entities.DisbursementResponse;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;
import pro.bakoai.apipvittransaction.resources.AirtelAccountBalanceResponse;

@Service
@Slf4j
public class AirtelService {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AirtelService(RestClient.Builder restClient, ApplicationProperties properties, ObjectMapper objectMapper, RequestInterceptor requestInterceptor) {
        this.objectMapper = objectMapper;
        this.restClient = restClient
                .baseUrl(properties.getAirtelBasePath())
                .requestInterceptor(requestInterceptor)
                .build();
    }


    public CollectionResponse collection(CollectionAirtelRequest body, String xCountry, String xCurrency) {

        return  restClient.post()
                .uri("/collection")
                .header("X-Country", Helper.formatCountryForAirtelRequest(xCountry))
                .header("X-Currency", Helper.formatCurrencyForAirtelRequest(xCurrency))
                .body(body)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (request, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(CollectionResponse.class);
    }


    public DisbursementResponse disbursement(DisbursementAirtelRequest body, String xCountry, String xCurrency) {
        return  restClient.post()
                .uri("/disbursements/payments")
                .header("X-Country", Helper.formatCountryForAirtelRequest(xCountry))
                .header("X-Currency", Helper.formatCurrencyForAirtelRequest(xCurrency))
                .body(body)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (request, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(DisbursementResponse.class);
    }

    public AirtelStatusResponse getAirtelStatus(String transactionId, String xCountry, String xCurrency, TransactionOperation operation, String type) {
        String url = (operation.equals(TransactionOperation.PAYMENT) || operation.equals(TransactionOperation.PHYSICAL_PAYMENT)) ? "/collection/" + transactionId : "/disbursements/" + transactionId + "?type=" + type;

        return restClient.get()
                .uri(url)
                .header("X-Country", Helper.formatCountryForAirtelRequest(xCountry))
                .header("X-Currency", Helper.formatCurrencyForAirtelRequest(xCurrency))
                .retrieve()
                .body(AirtelStatusResponse.class);
    }

    public AirtelStatusResponse getAirtelStatusWithCredentials(AirtelStatusWithCredentialsRequest request) {
        String url = (request.getOperation().equals(TransactionOperation.PAYMENT) || request.getOperation().equals(TransactionOperation.PHYSICAL_PAYMENT)) ? "/collection/inquiry" : "/disbursements/inquiry";

        return restClient.post()
                .uri(url)
                .body(request)
                .retrieve()
                .body(AirtelStatusResponse.class);

    }

    public KYCInternalResponse kyc(String phoneNumber, String xCountry, String xCurrency) {
        return  restClient.get()
                .uri("/account/kyc/{phoneNumber}", phoneNumber)
                .header("X-Country", Helper.formatCountryForAirtelRequest(xCountry))
                .header("X-Currency", Helper.formatCurrencyForAirtelRequest(xCurrency))
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (request, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(KYCInternalResponse.class);
    }

    public AirtelAccountBalanceResponse getAccountBalance() {
        return restClient.get()
                .uri("/account/balance")
                .header("X-Country", "GA")
                .header("X-Currency", "CFA")
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (request, response) -> {
                    Helper.throwRightError(response, objectMapper);
                })
                .body(AirtelAccountBalanceResponse.class);
    }


    


}
