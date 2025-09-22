package pro.bakoai.apipvittransaction.resources;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.entities.SystemAccountAudit;
import pro.bakoai.apipvittransaction.services.SystemAccountAuditService;
import pro.bakoai.apipvittransaction.services.SystemAccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pro.bakoai.apipvittransaction.entities.dtos.SystemAccountWithdrawalRequest;
import pro.bakoai.apipvittransaction.services.SystemAccountService;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/system-account")
@Tag(name = "SystemAccount Resource")
public class SystemAccountResource {
    private final SystemAccountAuditService systemAccountAuditService;

    @GetMapping("/update/ambiguous-audit")
    public void updateAmbiguousAudit(@RequestParam String referenceId) {
        systemAccountAuditService.updateAmbiguousCommission(referenceId);
    }
    private final SystemAccountService systemAccountService;

    @PostMapping("/withdrawal")
    public ResponseEntity<String> withdrawal(@RequestBody SystemAccountWithdrawalRequest request) {
        systemAccountService.withdrawal(request);
        return ResponseEntity.ok("Transaction completed successfully");
    }
}
