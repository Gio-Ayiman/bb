package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "COUNTRIES")
public class Country {
    @Id
    private Long id;

    @Column(name = "NAME")
    private String name;

    @Column(name = "ISO_CODE")
    private String isCode;

}
