package pro.bakoai.apipvittransaction.entities.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TerminalResponse {
    private String code;
    private String label;
    private String transactionType;
    private String alias;
    private String emv;
    private String accountOperationCode;
}
