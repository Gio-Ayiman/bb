package pro.bakoai.apipvittransaction.resources.v2;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.entities.dtos.GimacRequestUpdate;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacKycResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.entities.request.v2.KycResponse;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

@RequiredArgsConstructor
@RestController
@Tag(name = "Callback Resource")
@Slf4j
public class GimacResource {

    private final GimacTransactionService gimacTransactionService;

    @PostMapping("/gimac/kyc")
    public ResponseEntity<GimacKycResponse> kyc(@RequestBody GimacRequest kyc) {
        GimacKycResponse response = gimacTransactionService.getKyc(kyc);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/merchants/purchase")
    public ResponseEntity<GimacResponseCallback> merchantPurchase(@RequestBody GimacRequest merchantPurchaseRequest) {
        GimacResponseCallback response = gimacTransactionService.handleMerchantPurchase(merchantPurchaseRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/payments/update")
    public ResponseEntity<GimacResponseCallback> handleUpdate(@RequestBody GimacRequestUpdate updateRequest) {
        GimacResponseCallback response = gimacTransactionService.updatePayment(updateRequest);
        return ResponseEntity.ok(response);
    }
}
