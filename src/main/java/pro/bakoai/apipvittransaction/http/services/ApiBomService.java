package pro.bakoai.apipvittransaction.http.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.entities.PvitCaisseLogin;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;

@Slf4j
@Service
public class ApiBomService {
    private final RestClient restClient;

    public ApiBomService(RestClient.Builder restClient, ApplicationProperties applicationProperties, RequestInterceptor requestInterceptor) {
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
                .body(String.class);
    }

    public String pvitCaisseOperators() {
        log.info("## ApiBomService.pvitCaisseOperators()");

        return restClient.get()
                .uri("/v1/pvit-caisse/operators")
                .retrieve()
                .body(String.class);
    }
}
