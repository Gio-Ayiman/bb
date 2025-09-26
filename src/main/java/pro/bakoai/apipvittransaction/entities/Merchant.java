package pro.bakoai.apipvittransaction.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "MERCHANT_ACCOUNTS")
public class Merchant {
    @Id
    private Long id;

    @Column(name = "EMAIL")
    private String email;

    @Column(name = "PHONE")
    private String phone;

    @Column(name = "SLUG")
    private String slug;

    @Column(name = "ACTIVE")
    private boolean active;

    @Column(name = "NICKNAME")
    private String nickname;

    @Column(name = "CREATED_AT")
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "merchant")
    private List<AccountOperation> accountOperations;

    @OneToOne
    @JoinColumn(name = "OWNER_ID", referencedColumnName = "ID")
    private User owner;

    @Column(name = "LAST_WARNING_SENT_AT")
    private LocalDateTime lastWarningSentAt;


    @ManyToOne
    @JoinColumn(name = "CITY_ID", referencedColumnName = "ID")
    private City city;
}
