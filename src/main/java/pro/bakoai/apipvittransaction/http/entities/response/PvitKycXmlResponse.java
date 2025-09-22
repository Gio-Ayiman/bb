package pro.bakoai.apipvittransaction.http.entities.response;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JacksonXmlRootElement(localName = "REPONSE")
public class PvitKycXmlResponse {
    @JacksonXmlProperty(localName = "INTERFACEID")
    private String interfaceId;

    @JacksonXmlProperty(localName = "STATUT")
    private String statut;

    @JacksonXmlProperty(localName = "NUMERO_CLIENT")
    private String numeroClient;

    @JacksonXmlProperty(localName = "NOM")
    private String nom;

    @JacksonXmlProperty(localName = "PRENOMS")
    private String prenoms;
}
