package pro.bakoai.apipvittransaction.resources.v2;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.enums.OperatorType;
import pro.bakoai.apipvittransaction.services.KYCService;
import pro.bakoai.apipvittransaction.services.KycServiceV2;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/kyc")
@Tag(name = "KYC Resource V2")
public class KYCResourceV2 {
    private final KycServiceV2 kycService;
    private final KYCService kycServiceV1;

    @GetMapping
    public ResponseEntity<Object> getKyc(@RequestParam(required = false) OperatorType type, @RequestParam(required = false) String identifier, @RequestParam(required = false) String participantCode, @RequestParam boolean isTestMode) {
        if (type == null || participantCode == null) {
            return ResponseEntity
                    .ok(kycServiceV1.getKyc(identifier, isTestMode));
        }


        Object response = kycService.getKyc(type, identifier, participantCode, isTestMode);

        return ResponseEntity.ok(response);
    }
}
