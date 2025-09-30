package pro.bakoai.apipvittransaction.http.services;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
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

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class PVitV1Service {
    private final RestClient restClient;
    private final ApplicationProperties properties;
    private final XmlMapper xmlMapper;

    public PVitV1Service(RestClient.Builder restClient, ApplicationProperties props, RequestInterceptor requestInterceptor) {
        this.properties = props;
        this.restClient = restClient
                .baseUrl(properties.getPvit().getBaseUrl())
                .requestInterceptor(requestInterceptor)
                .build();
        this.xmlMapper = new XmlMapper();
        this.xmlMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }


    public KycResponse getAirtelKyc(String phoneNumber) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("action", "8");
        form.add("operateur", "AM");
        form.add("code_marchand", properties.getPvit().getMerchantCode());
        form.add("numero_client", phoneNumber);
        form.add("token", properties.getPvit().getToken());

        try {
            String body = restClient.post()
                    .uri("/pvit-secure-full-api-v3.kk")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .accept(MediaType.ALL)
                    .body(form)
                    .retrieve()
                    .body(String.class);

            if (!StringUtils.hasText(body)) {
                log.error("PVit API returned empty body");
                throw new IllegalStateException("Réponse KYC vide");
            }

            String lower = body.toLowerCase();
            if (lower.contains("<html")) {
                log.error("Réponse HTML inattendue du KYC: {}", body.substring(0, Math.min(body.length(), 500)));
                throw new IllegalStateException("La passerelle a renvoyé une page HTML au lieu d’un XML KYC.");
            }

            String sanitized = body.strip();

            PvitKycXmlResponse xml = xmlMapper.readValue(sanitized.getBytes(StandardCharsets.UTF_8), PvitKycXmlResponse.class);

            String fullName;

            if ((xml.getNom() == null || xml.getNom().isEmpty()) && (xml.getPrenoms() == null || xml.getPrenoms().isEmpty())) {
                fullName = "NO NAME";
            } else {
                fullName = Stream.of(xml.getNom(), xml.getPrenoms())
                        .filter(StringUtils::hasText)
                        .map(String::trim)
                        .collect(Collectors.joining(" ")).trim();
            }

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
