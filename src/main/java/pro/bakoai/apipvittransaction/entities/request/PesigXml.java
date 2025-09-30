package pro.bakoai.apipvittransaction.entities.request;

import jakarta.xml.bind.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter @Setter
@XmlRootElement(name = "PesigXml")
@XmlAccessorType(XmlAccessType.FIELD)
public class PesigXml {

    @XmlElement(name = "Header")
    private PsigHeader header;

    @XmlElement(name = "Body")
    private PsigBody body;
}
