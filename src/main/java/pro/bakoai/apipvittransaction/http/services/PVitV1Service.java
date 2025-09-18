package pro.bakoai.apipvittransaction.http.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import pro.bakoai.apipvittransaction.entities.KycResponse;
import pro.bakoai.apipvittransaction.http.config.ApplicationProperties;
import pro.bakoai.apipvittransaction.http.entities.response.PvitKycXmlResponse;
import pro.bakoai.apipvittransaction.http.interceptors.RequestInterceptor;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class PVitV1Service {
    private final RestClient restClient;
    private final ApplicationProperties properties;

    public PVitV1Service(RestClient.Builder restClient, ApplicationProperties props, RequestInterceptor requestInterceptor) {
        this.properties = props;
        this.restClient = restClient
                .baseUrl(properties.getPvit().getBaseUrl())
                .requestInterceptor(requestInterceptor)
                .build();
    }


    public KycResponse getAirtelKyc(String phoneNumber) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("action", "8");
        form.add("operateur", "AM");
        form.add("code_marchand", properties.getPvit().getMerchantCode());
        form.add("numero_client", phoneNumber);
        form.add("token", properties.getPvit().getToken());

        try {
            PvitKycXmlResponse xml = restClient.post()
                    .uri("/api/pvit-secure-full-api-v3.kk")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .accept(MediaType.APPLICATION_XML)
                    .body(form)
                    .retrieve()
                    .body(PvitKycXmlResponse.class);

            if (xml == null) {
                log.error("PvitKycXmlResponse is null");
                throw new IllegalStateException("Réponse KYC vide");
            }

            String fullName = Stream.of(xml.getNom(), xml.getPrenoms())
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .collect(Collectors.joining(" ")).trim();

            boolean isActive = "200".equalsIgnoreCase(String.valueOf(xml.getStatut()).trim());

            return KycResponse.builder()
                    .fullName(fullName)
                    .phoneNumber(xml.getNumeroClient())
                    .isActive(isActive)
                    .build();

        } catch (RestClientResponseException e) {
            log.error("Erreur HTTP KYC Airtel (status={}): {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            throw e;
        } catch (Exception e) {
            log.error("Erreur lors de l'appel KYC Airtel", e);
            throw new RuntimeException("Impossible de récupérer le KYC", e);
        }
    }
}
