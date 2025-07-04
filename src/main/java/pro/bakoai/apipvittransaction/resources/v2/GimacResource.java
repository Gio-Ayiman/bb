package pro.bakoai.apipvittransaction.resources.v2;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacMerchantPurchaseRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.services.GimacTransactionService;

@RequestMapping("/merchants")
@RequiredArgsConstructor
@RestController
@Tag(name = "Callback Resource")
@Slf4j
public class GimacResource {

    private final GimacTransactionService gimacTransactionService;

    @PostMapping("purchase")
    public ResponseEntity<GimacResponseCallback> merchantPurchase(@RequestBody GimacMerchantPurchaseRequest merchantPurchaseRequest) {
        GimacResponseCallback response = gimacTransactionService.handleMerchantPurchase(merchantPurchaseRequest);
        return ResponseEntity.ok(response);
    }
}
