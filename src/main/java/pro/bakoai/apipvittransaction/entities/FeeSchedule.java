package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Entity
@Table(name= "FEE_SCHEDULES")
public class FeeSchedule {
    @Id
    private Long id;
    private String label;
    private boolean active;

    @Column(name = "IS_DEFAULT")
    private Boolean isDefault;
}
