package pro.bakoai.apipvittransaction.resources.v2;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import pro.bakoai.apipvittransaction.entities.dtos.TerminalResponse;
import pro.bakoai.apipvittransaction.services.QrCodeService;

import java.util.List;


@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/v2/account-operations/{accountOperationCode}/terminals")
@Tag(name = "Terminals", description = "Gestion des terminaux et QR statiques par compte d’opération")
@Slf4j
public class AccountOperationResourceV2 {

    private final QrCodeService qrCodeService;

    @Operation(summary = "Lister les terminaux d’un compte d’opération")
    @GetMapping
    public ResponseEntity<List<TerminalResponse>> getTerminals(
            @PathVariable @NotBlank String accountOperationCode
    ) {
        List<TerminalResponse> responses = qrCodeService.getTerminals(accountOperationCode);
        return ResponseEntity.ok(responses);
    }

    @Operation(summary = "Récupérer un terminal précis d’un compte d’opération")
    @GetMapping(value = "/{terminalId}", produces = {MediaType.IMAGE_PNG_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<?> getTerminalById(
            @PathVariable @NotBlank String accountOperationCode,
            @PathVariable @NotBlank String terminalId,
            @RequestParam(defaultValue = "300") int size,
            @RequestParam(defaultValue = "1") int padding,
            @RequestHeader(value = HttpHeaders.ACCEPT, defaultValue = MediaType.IMAGE_PNG_VALUE) String header
    ) {
        Object response = qrCodeService.getTerminal(terminalId, accountOperationCode, size, padding, header);

        return ResponseEntity.status(HttpStatus.OK)
                .contentType(header.equals(MediaType.IMAGE_PNG_VALUE) ? MediaType.IMAGE_PNG : MediaType.APPLICATION_JSON )
                .body(response);
    }
}