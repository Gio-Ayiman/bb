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
@ConfigurationProperties(prefix = "airtel")
public class AirtelFeeProperties {
    private Double commissionFeeRate;
    private Double pushPercentage;
}
