package pro.bakoai.apipvittransaction.resources;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pro.bakoai.apipvittransaction.entities.CallbackObject;
import pro.bakoai.apipvittransaction.entities.CallbackResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacMerchantPurchaseRequest;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacResponseCallback;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.services.CallbackHandlerService;
import pro.bakoai.apipvittransaction.services.TransactionService;

@RequestMapping("/callback")
@RequiredArgsConstructor
@RestController
@Tag(name = "Callback Resource")
@Slf4j
public class CallbackResource {
    private final TransactionService transactionService;
    private final CallbackHandlerService callbackHandlerService;

    @PostMapping
    public void receiveCallback(@RequestBody CallbackObject callback) {
        log.info("#### CallbackResource.receiveCallback({}, {}", callback.getStatus(), callback.getRealReferenceId());
        callbackHandlerService.handleOperatorCallback(callback.getReferenceId(), TransactionStatus.valueOf(callback.getStatus()), callback.getSms(), callback.getRealReferenceId());
    }


    @PostMapping("/gimac")
    public ResponseEntity<GimacResponseCallback> receiveGimacCallback(@RequestBody GimacMerchantPurchaseRequest callback) {
       GimacResponseCallback response = callbackHandlerService.handleGimacCallback(callback);
       return ResponseEntity.ok(response);
    }



    @PostMapping("/response")
    public void responseCallback(@RequestBody CallbackResponse callbackResponse) {
        transactionService.updateMerchantCallbackResponse(callbackResponse);
    }

    @GetMapping("/resend-callback")
    public void resendCallback(@RequestParam String operatorTransactionId) {
        callbackHandlerService.resendCallback(operatorTransactionId);
    }
}
