package pro.bakoai.apipvittransaction.core.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GimacException extends RuntimeException {
    private String error;
    private String error_description;
}
