package pro.bakoai.apipvittransaction.resources;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pro.bakoai.apipvittransaction.http.entities.PvitCaisseLogin;
import pro.bakoai.apipvittransaction.services.PvitCaisseService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/pvit-caisse")
@Slf4j
public class PvitCaisseResource {

    private final PvitCaisseService pvitCaisseService;

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody PvitCaisseLogin login) {
        String response = pvitCaisseService.login(login);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(response);
    }

    @GetMapping("/operators")
    public ResponseEntity<String> getOperators() {
        log.info("getOperators");
        String response = pvitCaisseService.getOperators();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(response);
    }
}
