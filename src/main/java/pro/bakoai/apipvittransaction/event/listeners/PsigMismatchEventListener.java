package pro.bakoai.apipvittransaction.event.listeners;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.dtos.PsigMismatchCsv;
import pro.bakoai.apipvittransaction.event.PsigMismatchEvent;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
public class PsigMismatchEventListener {

    @Async
    @EventListener
    public void onPsigMismatchEvent(PsigMismatchEvent event) {
        List<PsigMismatchCsv> mismatches = event.getMismatches();
        String fileName = "NOT_FOUND_" + (event.isPsig() ? "PSIG": "PVIT") + "_" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyyyy")) + ".csv";

        try (PrintWriter writer = new PrintWriter(new File(fileName))) {
            writer.println("ID,DATE,AMOUNT,VOUCHER,ERROR_TYPE");
            for (PsigMismatchCsv line : mismatches) {
                writer.printf("%d,%s,%.2f,%s,%s%n",
                    line.id(),
                    line.transactionDate(),
                    line.amount(),
                    line.voucher(),
                    line.errorType().name()
                );
            }
        } catch (IOException e) {
           log.error("Erreur lors de l'écriture du fichier CSV {}", e.getMessage());
        }
    }
}
