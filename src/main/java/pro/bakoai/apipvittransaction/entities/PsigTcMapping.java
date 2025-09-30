package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "PSIG_TC_MAPPING")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PsigTcMapping {
  @Id
  private String tc;

  @Column(name = "REF_TYPE")
  private String refType;

  @Column(name = "OPERATION")// PURCHASE_REFERENCE | OPERATOR_TRANSACTION_ID
  private String operation;        // PAYMENT | GIVE_CHANGE | ...
}