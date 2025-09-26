package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "CONFIG_PROPERTIES")
public class ConfigProperties {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "KEY",unique = true, nullable = false)
    private String key;

    @Column(name = "VALUE", nullable = false)
    private String value;
}
