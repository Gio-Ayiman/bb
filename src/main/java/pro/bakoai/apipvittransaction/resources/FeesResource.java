package pro.bakoai.apipvittransaction.resources;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.entities.FeesResponse;
import pro.bakoai.apipvittransaction.entities.FeesResponseV2;
import pro.bakoai.apipvittransaction.entities.PvitFeesResponse;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.services.FeeScheduleService;

@RestController
@RequiredArgsConstructor
public class FeesResource {
    private final FeeScheduleService feeScheduleService;

    @GetMapping("/fees")
    public ResponseEntity<PvitFeesResponse> calculateFees(@RequestParam String accountOperationCode, @RequestParam Double amount, @RequestParam TransactionOperation transactionOperation) {
        PvitFeesResponse response = feeScheduleService.getTotalFees(accountOperationCode, amount, transactionOperation);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/v2/get-fees")
    public ResponseEntity<FeesResponseV2> calculateFees(
            @RequestParam String accountOperationCode,
            @RequestParam Double amount,
            @RequestParam TransactionOperation transactionType,
            @RequestParam String operatorCode
    ) {
        FeesResponseV2 response = feeScheduleService.getTotalFees(accountOperationCode, amount, transactionType, operatorCode);

        return ResponseEntity.ok(response);
    }
}
