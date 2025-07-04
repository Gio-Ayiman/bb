package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@ToString
@Entity
@Table(name= "OPERATOR_FEE_SCHEDULES")
public class OperatorFeeSchedule extends SuperFeeSchedule {
}
