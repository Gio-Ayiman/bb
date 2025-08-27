package pro.bakoai.apipvittransaction.services.psig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.entities.ApiSource;
import pro.bakoai.apipvittransaction.entities.PsigProcess;
import pro.bakoai.apipvittransaction.entities.PsigTcMapping;
import pro.bakoai.apipvittransaction.entities.TransactionFinal;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.repositories.PsigProcessRepository;
import pro.bakoai.apipvittransaction.repositories.PsigTcMappingRepository;
import pro.bakoai.apipvittransaction.repositories.TransactionFinalRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PsigReconcileService {

  private final PsigProcessRepository psigRepo;
  private final PsigTcMappingRepository tcMapRepo;
  private final TransactionFinalRepository txRepo;

  public ReconcileResult reconcile(LocalDate day) throws IOException {
    List<PsigProcess> psig = psigRepo.findByProcessingDate(day);
    List<String[]> notFoundInPVit = new ArrayList<>();
    List<String[]> notFoundInPSIG = new ArrayList<>();

    // PSIG -> PVit
    for (PsigProcess p : psig) {
      String refType = tcMapRepo.findById(p.getTc())
          .map(PsigTcMapping::getRefType).orElse("PURCHASE_REFERENCE"); // défaut
      boolean ok = switch (refType) {
        case "PURCHASE_REFERENCE" -> matchPurchase(p);
        case "OPERATOR_TRANSACTION_ID" -> matchOperatorTxn(p);
        default -> false;
      };
      if (!ok) {
        notFoundInPVit.add(new String[]{
            p.getRetrievalReferenceNumber(), p.getTc(),
            String.valueOf(p.getAuthorizedAmount()), p.getAuthorizationCurrencyCode(),
            p.getPsigStatus(), "TRANSACTION_NOT_FOUND_OR_MISMATCH"
        });
      }
    }

    // PVit -> PSIG (ex: toutes transactions SUCCESS du jour)
    LocalDateTime from = day.atStartOfDay(), to = day.atTime(LocalTime.MAX);
    for (TransactionFinal t : txRepo.findAllByStatusAndDateBetween(TransactionStatus.SUCCESS, from, to, ApiSource.GIMAC)) {
      boolean present = findMatchingPsig(t, psig);
      if (!present) {
        notFoundInPSIG.add(new String[]{
            t.getPurchaseReference(), t.getOperatorTransactionId(),
            String.valueOf(t.getAmount()), t.getCurrency(),
            t.getStatus().name(), "MISSING_IN_PSIG"
        });
      }
    }

    // exporter CSV si besoin…
    return new ReconcileResult(notFoundInPVit, notFoundInPSIG);
  }

  private boolean matchPurchase(PsigProcess p) {
    return txRepo.findByPurchaseReference(p.getRetrievalReferenceNumber())
        .map(t -> amountOk(t, p) && currencyOk(t, p) && statusOk(t, p)).orElse(false);
  }
  private boolean matchOperatorTxn(PsigProcess p) {
    return txRepo.findByOperatorTransactionId(p.getRetrievalReferenceNumber())
        .map(t -> amountOk(t, p) && currencyOk(t, p) && statusOk(t, p)).orElse(false);
  }
  private boolean amountOk(TransactionFinal t, PsigProcess p) {
    return BigDecimal.valueOf(t.getAmount()).compareTo(p.getAuthorizedAmount()) == 0;
  }
  private boolean currencyOk(TransactionFinal t, PsigProcess p) {
    return Objects.equals(t.getCurrency(), p.getAuthorizationCurrencyCode());
  }
  private boolean statusOk(TransactionFinal t, PsigProcess p) {
    return "SUCCESS".equalsIgnoreCase(p.getPsigStatus()) && t.getStatus() == TransactionStatus.SUCCESS;
  }

  private boolean findMatchingPsig(TransactionFinal t, List<PsigProcess> psigs) {
    // Heuristique selon ce que mappe le TC ; ici on teste d’abord par purchaseReference
    return psigs.stream().anyMatch(p ->
        (t.getPurchaseReference() != null && t.getPurchaseReference().equals(p.getRetrievalReferenceNumber()) && amountOk(t, p) && currencyOk(t, p) && statusOk(t, p))
        ||
        (t.getOperatorTransactionId() != null && t.getOperatorTransactionId().equals(p.getRetrievalReferenceNumber()) && amountOk(t, p) && currencyOk(t, p) && statusOk(t, p))
    );
  }

  public record ReconcileResult(List<String[]> notInPVit, List<String[]> notInPsig) {}
}
