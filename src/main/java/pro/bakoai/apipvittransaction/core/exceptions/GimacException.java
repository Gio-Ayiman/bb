package pro.bakoai.apipvittransaction.core.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GimacException extends RuntimeException {
    private String state;
    private String error;
    private String error_description;

    public GimacException(String error, String error_description) {
        this.error = error;
        this.error_description = error_description;
    }

    public GimacException(String state, String error, String error_description) {
        this.state = state;
        this.error = error;
        this.error_description = error_description;
    }
}
