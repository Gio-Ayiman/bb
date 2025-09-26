package pro.bakoai.apipvittransaction.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "gimac")
public class GimacProperties {
    private String bakoaiId;
    private String bakoaiWalletId;
    private String bakoaiAcquirerId;
    private String merchantCategoryCode;
    private String merchantName;
    private String callbackUrl;
    private String bakoaiWalletTarget;
    private int transactionExpirationDate;
}
