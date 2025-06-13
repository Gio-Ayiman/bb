package pro.bakoai.apipvittransaction.http.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
@Getter
@Setter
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
}
