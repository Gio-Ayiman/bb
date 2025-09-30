package pro.bakoai.apipvittransaction.services;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.http.entities.PvitCaisseLogin;
import pro.bakoai.apipvittransaction.http.services.ApiBomService;

@Service
@RequiredArgsConstructor
@Slf4j
public class PvitCaisseService {
    private final ApiBomService apiBomService;


    public String login(PvitCaisseLogin login) {
        return apiBomService.pvitCaisseLogin(login);
    }

    public String getOperators() {
        return apiBomService.pvitCaisseOperators();
    }
}
