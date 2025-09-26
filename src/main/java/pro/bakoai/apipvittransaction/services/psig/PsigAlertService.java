package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.PsigProps;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.services.notifications.NotificationManager;

import java.nio.file.Path;
import java.util.Collection;

@Slf4j
@Service
@RequiredArgsConstructor
public class PsigAlertService {
    private final PsigFormatReportService psigFormatReportService;
    private final PsigProps props;
    private final NotificationManager notificationManager;

    public void sendAll(Collection<String> psigFilenames, boolean success, int anomalies, Path csv1, Path csv2) {
        log.info("Envoie des rapports PSIG");

        String status = success ? props.getReport().getSuccessLabel() : props.getReport().getFailLabel();

        NotificationDto mail = psigFormatReportService.formatMailReport(
                psigFilenames,
                status,
                anomalies,
                csv1,
                csv2
        );

        NotificationDto whatsapp = psigFormatReportService.formatWhatsAppReport(
                psigFilenames,
                success,
                anomalies
        );

        notificationManager.sendNotification(mail);
        notificationManager.sendNotification(whatsapp);
    }


}
