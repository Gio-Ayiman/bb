package pro.bakoai.apipvittransaction.http.config;

import lombok.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Data
@Configuration
@ConfigurationProperties(prefix = "application")
public class ApplicationProperties {
    private String airtelBasePath;
    private String visaBasePath;
    private String moovBasePath;
    private String gimacBasePath;
    private int transactionFailedCode;
    private int transactionSuccessCode;
    private String bomBasePath;
    private final Pvit pvit = new Pvit();

    @Data
    public static class Pvit {
        private String baseUrl;
        private String token;
        private String merchantCode;
    }
}
