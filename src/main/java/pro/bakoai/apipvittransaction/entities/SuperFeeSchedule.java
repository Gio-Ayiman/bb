package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString
@MappedSuperclass
@Inheritance(strategy = InheritanceType.TABLE_PER_CLASS)
public class SuperFeeSchedule {
    @Id
    private Long id;

    @Column(name = "MIN")
    private Double min;

    @Column(name = "MAX")
    private Double max;

    @Column(name = "VARIABLE_PART_CAP")
    private Double cap;

    @Column(name = "FIXED_PART")
    private Double fixedPart;

    @Column(name = "VARIABLE_PART")
    private Double variablePart;

    @Column(name = "ACTIVE")
    private Boolean active;

    @Column(name = "OPERATOR_ID")
    private Long operatorId;

    @Column(name = "CREATED_AT")
    private LocalDateTime createdAt;

    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @Column(name = "OPERATOR_CODE")
    private String operatorCode;

    @Column (name = "TYPE_TRANSACTION_CODE")
    private String typeTransactionCode;


}
