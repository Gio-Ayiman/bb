package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.config.PsigProps;
import pro.bakoai.apipvittransaction.entities.dtos.NotificationDto;
import pro.bakoai.apipvittransaction.enums.NotificationChannel;

import java.nio.file.Path;
import java.util.Collection;

@Service
@RequiredArgsConstructor
public class PsigFormatReportService {
  private final PsigProps props;

  public NotificationDto formatMailReport(Collection<String> fileNames, String globalStatus,
                         int anomaliesCount, Path csv1, Path csv2) {

    NotificationDto.NotificationDtoBuilder builder = NotificationDto.builder();

    builder.recipients(props.getReport().getMailTo());
    String subject = "%s Rapport PSIG | Fichiers:%s | Statut:%s | Anomalies:%d"
        .formatted(props.getReport().getMailSubjectPrefix(),
                   String.join(",", fileNames), globalStatus, anomaliesCount);
    builder.title(subject);

    String body = """
      Fichiers PSIG traités : <strong>%s</strong> <br/>
      Statut global du traitement : <strong>%s</strong> <br/>
      Nombre de transactions problématiques : <strong>%d</strong> <br/>
      
      """.formatted(String.join(", ", fileNames), globalStatus, anomaliesCount);

    builder.message(body);
    /*List<File> attachments = new ArrayList<>();
    if (csv1 != null && Files.exists(csv1)) attachments.add(csv1.toFile());
    if (csv2 != null && Files.exists(csv2)) attachments.add(csv2.toFile());

    if (!attachments.isEmpty()) builder.attachments(attachments);*/
    builder.channel(NotificationChannel.EMAIL.getValue());
    return builder.build();
  }

  public NotificationDto formatWhatsAppReport(Collection<String> fileNames, boolean success,
                                          int anomaliesCount) {
    String status = success ? props.getReport().getSuccessLabel() : props.getReport().getFailLabel();

    String waMsg = """
      PSIG: fichiers traités: %s
      Statut: %s
      Anomalies: %d
      """.formatted(String.join(", ", fileNames), status, anomaliesCount);

    return NotificationDto.builder()
            .title("RAPPORT RECONCILIATION FICHIER PSIG")
            .channel(NotificationChannel.WHATSAPP.getValue())
            .message(waMsg)
            .recipients(props.getReport().getWhatsappRecipients())
            .build();
  }
}