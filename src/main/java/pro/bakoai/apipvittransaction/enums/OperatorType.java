package pro.bakoai.apipvittransaction.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum OperatorType {
    ACCOUNT("ACCOUNT"),
//    IBAN("ACCOUNT"),
    WALLET("WALLET");

    private final String code;
}
