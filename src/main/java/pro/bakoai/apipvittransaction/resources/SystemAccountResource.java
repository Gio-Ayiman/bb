package pro.bakoai.apipvittransaction.resources;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final SystemAccountService systemAccountService;

    @PostMapping("/withdrawal")
    public ResponseEntity<String> withdrawal(@RequestBody SystemAccountWithdrawalRequest request) {
        systemAccountService.withdrawal(request);
        return ResponseEntity.ok("Transaction completed successfully");
    }
}
