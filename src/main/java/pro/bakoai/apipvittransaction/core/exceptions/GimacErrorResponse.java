package pro.bakoai.apipvittransaction.core.exceptions;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GimacErrorResponse {
    private String error;

    @JsonProperty("error_description")
    private String errorDescription;
}

