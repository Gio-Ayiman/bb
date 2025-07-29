package pro.bakoai.apipvittransaction.entities.request;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@XmlRootElement(name = "PsigDocument")
@XmlAccessorType(XmlAccessType.FIELD)
public class PsigDocument {

    @XmlElement(name = "Transaction")
    private List<PsigRecord> records;
}