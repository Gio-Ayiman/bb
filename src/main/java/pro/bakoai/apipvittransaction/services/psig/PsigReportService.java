package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.NotificationProperties;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.enums.NotificationChannel;
import pro.bakoai.apipvittransaction.event.AlertNotificationEvent;

import java.io.File;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PsigReportService {

    private final ApplicationEventPublisher eventPublisher;
    private final NotificationProperties notificationProperties;

    public void sendReport(
            List<String> psigFilenames,
            boolean success,
            int anomaliesCount,
            File anomaliesFile,
            File allProcessedFile
    ) {
        String status = success ? "SUCCESS" : "ECHEC";

        NotificationDto email = NotificationDto.builder()
            .channel(NotificationChannel.EMAIL.getValue())
            .title("Rapport PSIG")
            .recipients(String.join(",", notificationProperties.getTransactionStatusEmailRecipients()))
            .message(buildEmailMessage(psigFilenames, status, anomaliesCount))
            .attachments(List.of(anomaliesFile, allProcessedFile))
            .build();
        eventPublisher.publishEvent(new AlertNotificationEvent(this, email));


        NotificationDto whatsapp = NotificationDto.builder()
            .channel(NotificationChannel.WHATSAPP.getValue())
            .title("Rapport PSIG")
            .recipients(String.join(",", notificationProperties.getTransactionStatusWhatsappRecipients()))
            .message(buildWhatsAppMessage(psigFilenames, status, anomaliesCount))
            .build();
        eventPublisher.publishEvent(new AlertNotificationEvent(this, whatsapp));
    }

    private String buildEmailMessage(List<String> filenames, String status, int anomaliesCount) {
        return """
                Rapport PSIG

                Fichiers traités : %s
                Statut : %s
                Nombre de transactions problématiques : %d
                """.formatted(String.join(", ", filenames), status, anomaliesCount);
    }

    private String buildWhatsAppMessage(List<String> filenames, String status, int anomaliesCount) {
        return """
                Rapport PSIG :

                Fichiers traités : %s
                Statut : %s
                Problèmes détectés : %d
                """.formatted(String.join(", ", filenames), status, anomaliesCount);
    }
}
