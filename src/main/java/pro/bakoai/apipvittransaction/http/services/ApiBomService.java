package pro.bakoai.apipvittransaction.http.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pro.bakoai.apipvittransaction.core.exceptions.ErrorResponse;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.entities.PvitCaisseLogin;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class ApiBomService {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public ApiBomService(RestClient.Builder restClient, ApplicationProperties applicationProperties, RequestInterceptor requestInterceptor, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.restClient = restClient
                .baseUrl(applicationProperties.getBomBasePath())
                .requestInterceptor(requestInterceptor)
                .build();
    }


    public void notify(NotificationDto notification) {
        log.info("### ApiBomService.notify({})", notification.getTitle());

        restClient.post()
                .uri("/v1/notify")
                .body(notification)
                .retrieve();
    }


    public String pvitCaisseLogin(PvitCaisseLogin pvitCaisseLogin) {
        log.info("## ApiBomService.pvitCaisseLogin({})", pvitCaisseLogin.getLogin());

        return restClient.post()
                .uri("/v1/pvit-caisse/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(pvitCaisseLogin)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (req, response) ->
                    readAndThrowErrorFromResponse(response)
                )
                .body(String.class);
    }

    public String pvitCaisseOperators() {
        log.info("## ApiBomService.pvitCaisseOperators()");

        return restClient.get()
                .uri("/v1/pvit-caisse/operators")
                .retrieve()
                .body(String.class);
    }

    private void readAndThrowErrorFromResponse(ClientHttpResponse response) {
        try {
            String body = IOUtils.toString(response.getBody(), StandardCharsets.UTF_8);
            log.error(body);
            ErrorResponse errorResponse = this.objectMapper.readValue(body, ErrorResponse.class);
            errorResponse.setHttpStatusCode(response.getStatusCode().value());
            throw new UnprocessableOperationException(errorResponse);
        } catch (IOException exception) {
            log.error("### ERROR => SecurityService.readAndThrowErrorFromResponse(): Error reading response", exception);
            throw new UnprocessableOperationException(ErrorEnum.INTERNAL_SERVER_ERROR);
        }
    }
}
