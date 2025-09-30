package pro.bakoai.apipvittransaction.entities.request;

import jakarta.xml.bind.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@XmlAccessorType(XmlAccessType.FIELD)
public class PsigHeader {

    @XmlElement(name = "Direction")
    private String direction;

    @XmlElement(name = "MemberBusinessID")
    private String memberBusinessID;

    @XmlElement(name = "ProcessingDate")
    private String processingDate;

    @XmlElement(name = "FileSequenceNumber")
    private String fileSequenceNumber;

    @XmlElement(name = "TotalAssociationsNumber")
    private int totalAssociationsNumber;

    @XmlElement(name = "BodyType")
    private String bodyType;

    @XmlElement(name = "HashCode")
    private String hashCode;

    @XmlElement(name = "SystemStatus")
    private String systemStatus;

    @XmlElement(name = "SystemStatusDesc")
    private String systemStatusDesc;

}
