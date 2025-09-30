package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@Setter
@Entity
@ToString
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "OPERATORS")
public class Operator {
    @Id
    private Long id;

    @Column(name = "SLUG")
    private String code;

    @Column(name = "ACTIVE")
    private boolean active;

    @Column(name = "PARTICIPANT_CODE")
    private String participantCode;

    @Column(name = "TYPE")
    private String type;

    @Column(name = "IS_DEFAULT")
    private boolean primary;
}
