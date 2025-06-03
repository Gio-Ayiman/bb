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
    public void sendWarningForExactDay(int inactivityThreshold, int daysBeforeDeactivation) {
        int daysInactive = inactivityThreshold - daysBeforeDeactivation;
        LocalDateTime limitDate = LocalDateTime.now().minusDays(daysInactive);

        List<Merchant> merchants = merchantRepository.findInactiveMerchantsExactlySince(limitDate);
        sendToMerchants(merchants, HtmlTemplate.MERCHANT_WARNING, daysBeforeDeactivation);
    }

    @Transactional
    public void sendWarningsInRange(int inactivityThreshold, int fromDaysBefore, int toDaysBefore) {
        for (int d = fromDaysBefore; d >= toDaysBefore; d--) {
            int daysInactive = inactivityThreshold - d;
            LocalDateTime limitDate = LocalDateTime.now().minusDays(daysInactive);

            List<Merchant> merchants = merchantRepository.findInactiveMerchantsExactlySince(limitDate);
            sendToMerchants(merchants, HtmlTemplate.MERCHANT_WARNING, d);
        }
    }

    @Transactional
    public void deactivateMerchants(int inactivityThreshold) {
        LocalDateTime limitDate = LocalDateTime.now().minusDays(inactivityThreshold);

        List<Merchant> merchants = merchantRepository.findInactiveMerchantsExactlySince(limitDate);
        sendToMerchants(merchants, HtmlTemplate.MERCHANT_DEACTIVATED, 0);

        merchantRepository.deactivateMerchantsNotActiveSince(limitDate);
    }

    private void sendToMerchants(List<Merchant> merchants, HtmlTemplate template, int daysBeforeDeactivation) {
        merchants.forEach(merchant -> {
            String name = merchant.getOwner().getLastName() + " " + merchant.getOwner().getFirstName();
            sendAlert(name, merchant.getOwner().getEmail(), template, daysBeforeDeactivation);
        });
    }

    private void sendAlert(String merchantName, String merchantEmail, HtmlTemplate template, int days) {
        String html = TemplateHelper.loadHtmlTemplate(template.getFilename())
                .replace("{{merchant_name}}", merchantName)
                .replace("{{platform_name}}", "MyPVit");

        if (template.equals(HtmlTemplate.MERCHANT_WARNING)) {
            html = html.replace("{{days}}", String.valueOf(days));
        }

        NotificationDto notification = NotificationDto.builder()
                .title(template.getTitle())
                .message(html)
                .recipients(merchantEmail)
                .channel(NotificationChannel.EMAIL.getValue())
                .build();

        try {
            eventPublisher.publishEvent(new AlertNotificationEvent(this, notification));
        } catch (Exception e) {
            log.info("Error on sending alert to merchant {}", merchantEmail);
            log.error(e.getMessage(), e);
        }
    }



}
