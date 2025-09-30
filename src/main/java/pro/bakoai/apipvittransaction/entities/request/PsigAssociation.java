package pro.bakoai.apipvittransaction.entities.request;

import jakarta.xml.bind.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class PsigAssociation {

    @XmlAttribute(name = "name")
    private String name;

    @XmlAttribute(name = "TotalRecords")
    private int totalRecords;

    @XmlElement(name = "Transaction")
    private List<PsigRecord> transactions;
}
