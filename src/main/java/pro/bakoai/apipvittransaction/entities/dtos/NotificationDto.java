package pro.bakoai.apipvittransaction.entities.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.File;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private String message;
    private String recipients;
    private String sender;

    @JsonProperty(value = "canalkey")
    private String channel;
    private String title;
    private List<File> attachments;
}

