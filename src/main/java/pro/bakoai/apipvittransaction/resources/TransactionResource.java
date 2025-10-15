package pro.bakoai.apipvittransaction.resources;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pro.bakoai.apipvittransaction.core.exceptions.ErrorResponse;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.UpdateVisaStatusRequest;
import pro.bakoai.apipvittransaction.entities.request.UpdateVisaStatusResponse;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.services.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/transactions")
@Tag(name = "Transaction Resource")
@Slf4j
public class TransactionResource {
    private final TransactionService transactionService;
    private final TransactionWebService transactionWebService;
    private final StatusService statusService;
    private final KYCService kycService;
    private final TransactionDispatcherService transactionDispatcherService;
    private final QrCodeService qrCodeService;

    @PostMapping(produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE})
    @Operation(operationId = "transaction", summary = "Make transaction", description = "This API is used for make transaction - Last modified date = 28-03-2024", requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Transaction request", required = true, content = @Content(schema = @Schema(implementation = TransactionRequest.class))))
    @ApiResponse(responseCode = "200", description = "Transaction visaResponse", content = @Content(schema = @Schema(implementation = TransactionInstantResponse.class), mediaType = MediaType.APPLICATION_JSON_VALUE))
    @ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Object> transaction(@Valid @RequestBody TransactionRequest request) {
        Object response = transactionDispatcherService.dispatchTransaction(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/static-qr", produces = {MediaType.IMAGE_PNG_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<?> generateStaticQR(
            @RequestParam("accountOperationCode") String accountOperationCode,
            @RequestParam(value = "terminalId", required = false) String terminalId,
            @RequestParam(value = "terminalLabel", required = false) String terminalLabel,
            @RequestParam(value = "transactionType", required = false) TransactionOperation operation,
            @RequestParam(value = "callbackUrlCode", required = false) String callbackUrlCode,
            @RequestHeader(value = HttpHeaders.ACCEPT, defaultValue = MediaType.APPLICATION_JSON_VALUE) String header) {

        Object response = qrCodeService.staticQr(accountOperationCode, terminalId, operation, callbackUrlCode, header, terminalLabel);

        return ResponseEntity.status(HttpStatus.OK)
                .contentType(header.equals(MediaType.IMAGE_PNG_VALUE) ? MediaType.IMAGE_PNG : MediaType.APPLICATION_JSON )
                .body(response);
    }

    @GetMapping(value = "/dynamic-qr", produces = {MediaType.IMAGE_PNG_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<?> generateDynamicQr(
        @RequestParam("accountOperationCode") String accountOperationCode,
        @RequestParam Long amount,
        @RequestParam(value = "terminalId", required = false) String terminalId,
        @RequestParam("transactionType") TransactionOperation operation,
        @RequestParam("callbackUrlCode") String callbackUrlCode,
        @RequestParam(value = "reference", required = false) String reference,
        @RequestHeader(value = HttpHeaders.ACCEPT, defaultValue = MediaType.APPLICATION_JSON_VALUE) String header
    ) {
        Object response = qrCodeService.dynamic(accountOperationCode, amount, header, callbackUrlCode, operation, reference, terminalId);

        return ResponseEntity.status(HttpStatus.OK)
                .contentType(header.equals(MediaType.IMAGE_PNG_VALUE) ? MediaType.IMAGE_PNG : MediaType.APPLICATION_JSON )
                .body(response);
    }

    @PostMapping("/transaction-url/validate")
    public ResponseEntity<Object> validateTransactionUrl(@RequestBody @Valid ValidationTransactionUrlRequest request) {
        log.info("### TransactionResource.validateTransactionUrl({})", request);
//        Object object = transactionWebService.validateWebTransaction(request.getUrlKey(), request.getCustomerAccountNumber(), request.getOperatorCode());
        Object object = transactionDispatcherService.validateWebTransaction(request.getUrlKey(), request.getCustomerAccountNumber(), request.getOperatorCode());
        return ResponseEntity.ok(object);
    }

    @PostMapping("/transaction-url/initiate")
    public void initiate(@RequestParam String urlKey) {
        transactionDispatcherService.triggerTransactionUrl(urlKey);
    }

    @PostMapping(value = "/transaction-url/validate/link")
    public ResponseEntity<Object> validateTransactionLink(@RequestParam String urlKey) {
//        Object object =transactionWebService.validateWebTransaction(urlKey, null, null);
        log.info("### TransactionResource.validateTransactionLink({})", urlKey);
        Object object = transactionDispatcherService.validateWebTransaction(urlKey, null, null);
        return ResponseEntity.ok(object);
    }

    @GetMapping("/urlKey/{urlKey}")
    public ResponseEntity<TransactionUrlResponse> findTransactionUrlKey(@PathVariable String urlKey) {
        TransactionUrlResponse transactionUrl = transactionDispatcherService.findByUrlKey(urlKey);
        return ResponseEntity.ok(transactionUrl);
    }

    @GetMapping("/urlKey/{urlKey}/get-fees")
    public ResponseEntity<FeesResponse> getFees(@PathVariable String urlKey, @RequestParam String operator) {
        FeesResponse fees = transactionWebService.getFees(urlKey, operator);
        return ResponseEntity.ok(fees);
    }

    @PostMapping("/urlKey/{urlKey}/used")
    public void isUsed(@PathVariable String urlKey) {
        transactionWebService.usedLink(urlKey, false);
    }

    @PostMapping("/urlKey/{urlKey}/opened")
    public void isOpened(@PathVariable String urlKey) {
        transactionWebService.usedLink(urlKey, true);
    }

    @GetMapping("/check-status")
    public ResponseEntity<TransactionStatusResponse> checkTransactionStatus(@RequestParam String referenceId, @RequestParam TransactionOperation transOperation, @RequestParam String accountOperationCode) {
        TransactionStatusResponse status = transactionService.checkStatus(referenceId, transOperation, accountOperationCode);
        return ResponseEntity.ok(status);
    }

    @PostMapping("/visa/update-status")
    public ResponseEntity<UpdateVisaStatusResponse> updateStatusVisaTransaction(@RequestBody UpdateVisaStatusRequest request) {
        UpdateVisaStatusResponse response = transactionWebService.updateStatusVisaTransaction(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/refresh-status")
    public void refreshStatus(@RequestParam String operatorTransactionId) {
        statusService.refreshStatus(operatorTransactionId);
    }

    @GetMapping("/cron-refresh-status")
    public void cronRefreshPendingStatus(@RequestParam(name = "transactionLimit", defaultValue = "30") int transLimit, @RequestParam(name = "startMinutes", defaultValue = "65") int startMinutes,
                                         @RequestParam(name = "endMinutes", defaultValue = "1") int endMinutes,
                                         @RequestParam(name = "status", defaultValue = "PENDING") TransactionStatus status
    ){
        statusService.cronRefreshPendingStatus(transLimit, startMinutes, endMinutes, status);
    }

    @GetMapping("/cron-refresh-status-by-operator")
    public void cronRefreshPendingStatusByOperator(@RequestParam(name = "transactionLimit", defaultValue = "30") int transLimit, @RequestParam(name = "startMinutes", defaultValue = "65") int startMinutes,
                                         @RequestParam(name = "endMinutes", defaultValue = "1") int endMinutes,
                                         @RequestParam(name = "operation") TransactionOperation operation,
                                         @RequestParam(name = "operator") Operator operator,
                                         @RequestParam(name = "status", defaultValue = "PENDING") TransactionStatus status
    ){
        statusService.cronRefreshPendingStatusByOperator(transLimit, startMinutes, endMinutes, status, operator, operation);
    }



    @GetMapping("/cron-check-success-status")
    public void cronCheckSuccessStatus() {
        statusService.cronCheckSuccessTransactionOnEventTable();
    }

    @GetMapping("/get-kyc")
    public ResponseEntity<KycResponse> getKyc(@RequestParam(name = "phoneNumber") String phoneNumber, @RequestParam(name = "isTestMode") boolean isTestMode) {
        KycResponse kyc = kycService.getKyc(phoneNumber, isTestMode);
        return ResponseEntity.ok(kyc);
    }
}
