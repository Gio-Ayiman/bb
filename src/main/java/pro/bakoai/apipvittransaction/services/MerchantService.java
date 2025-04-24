package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.entities.Merchant;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.enums.HtmlTemplate;
import pro.bakoai.apipvittransaction.enums.NotificationChannel;
import pro.bakoai.apipvittransaction.event.AlertNotificationEvent;
import pro.bakoai.apipvittransaction.repositories.MerchantRepository;
import pro.bakoai.apipvittransaction.utils.TemplateHelper;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantService {
    private final MerchantRepository merchantRepository;
    private final ApplicationEventPublisher eventPublisher;


    @Transactional
    public void deactivateInactiveMerchants() {
        LocalDateTime limitDate = LocalDateTime.now().minusMonths(3);

        sendNotificationToInactiveMerchants(limitDate, HtmlTemplate.MERCHANT_DEACTIVATED);

        merchantRepository.deactivateMerchantsNotActiveSince(limitDate);
    }

    public void alertInactiveMerchants() {
        LocalDateTime limitDate = LocalDateTime.now().minusMonths(3).plusDays(14);

        sendNotificationToInactiveMerchants(limitDate, HtmlTemplate.MERCHANT_WARNING);

    }

    private void sendNotificationToInactiveMerchants(LocalDateTime limitDate, HtmlTemplate template) {
        List<Merchant> merchants = merchantRepository.findInactiveMerchantsSince(limitDate);


        merchants.forEach(merchant -> {
            String merchantName = merchant.getOwner().getLastName() + " " + merchant.getOwner().getFirstName();
            sendAlert(merchantName, merchant.getOwner().getEmail(), template);
        });
    }

    private void sendAlert(String merchantName, String merchantEmail, HtmlTemplate template) {
        String html = TemplateHelper.loadHtmlTemplate(template.getFilename())
                .replace("{{merchant_name}}", merchantName)
                .replace("{{platform_name}}", "MyPVit");

        NotificationDto notification = NotificationDto.builder()
                .title(template.getTitle())
                .message(html)
                .recipients(merchantEmail)
                .channel(NotificationChannel.EMAIL.getValue())
                .build();

        try {
            eventPublisher.publishEvent(new AlertNotificationEvent(this,notification));
        } catch (Exception e) {
            log.info("Error on sending alert notification to merchant {}", merchantEmail);
            log.error(e.getMessage(), e);
        }
    }


}
