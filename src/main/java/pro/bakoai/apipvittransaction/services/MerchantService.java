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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantService {
    private final MerchantRepository merchantRepository;
    private final ApplicationEventPublisher eventPublisher;


    @Transactional
    public void deactivateInactiveMerchants(int month) {
        LocalDateTime limitDate = LocalDateTime.now().minusMonths(month);

        sendNotificationToInactiveMerchants(limitDate, HtmlTemplate.MERCHANT_DEACTIVATED, false, 0);

        merchantRepository.deactivateMerchantsNotActiveSince(limitDate);
    }

    public void alertInactiveMerchants(int month, int days) {
        LocalDateTime limitDate = LocalDateTime.now().minusMonths(month).plusDays(days);

        sendNotificationToInactiveMerchants(limitDate, HtmlTemplate.MERCHANT_WARNING, true, days);
    }

    private void sendNotificationToInactiveMerchants(LocalDateTime limitDate, HtmlTemplate template, boolean isWarning, int daysBeforeDeactivation) {
        List<Merchant> merchants = merchantRepository.findInactiveMerchantsSince(limitDate);


        merchants.stream()
                .filter(m -> shouldSend(template, m, daysBeforeDeactivation))
                .forEach(merchant -> {
                    String merchantName = merchant.getOwner().getLastName() + " " + merchant.getOwner().getFirstName();
                    sendAlert(merchantName, merchant.getOwner().getEmail(), template, daysBeforeDeactivation);

                    if (isWarning) {
                        merchant.setLastWarningSentAt(LocalDateTime.now());
                        merchantRepository.save(merchant);
                    }
                });
    }

    private boolean shouldSend(HtmlTemplate template, Merchant merchant, int daysBeforeDeactivation) {
        if (!template.equals(HtmlTemplate.MERCHANT_WARNING)) return true;

        LocalDateTime lastSent = merchant.getLastWarningSentAt();
        if (lastSent == null) return true;

        long daysSinceLast = Duration.between(lastSent, LocalDateTime.now()).toDays();
        return daysSinceLast >= daysBeforeDeactivation;
    }

    private void sendAlert(String merchantName, String merchantEmail, HtmlTemplate template, int days) {
        String html = TemplateHelper.loadHtmlTemplate(template.getFilename())
                .replace("{{merchant_name}}", merchantName)
                .replace("{{platform_name}}", "MyPVit");

        if (template.equals(HtmlTemplate.MERCHANT_WARNING)) html = html.replace("{{days}}", String.valueOf(days));

        NotificationDto notification = NotificationDto.builder()
                .title(template.getTitle())
                .message(html)
                .recipients(merchantEmail)
                .channel(NotificationChannel.EMAIL.getValue())
                .build();

        try {
            eventPublisher.publishEvent(new AlertNotificationEvent(this, notification));
        } catch (Exception e) {
            log.info("Error on sending alert notification to merchant {}", merchantEmail);
            log.error(e.getMessage(), e);
        }
    }


}
