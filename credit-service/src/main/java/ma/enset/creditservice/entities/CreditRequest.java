package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.enums.SubmissionChannel;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String reference;

    @Column(nullable = false)
    private String clientId;

    private String clientName;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false)
    private Integer durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubmissionChannel channel;

    private String decisionReason;

    private String decidedBy;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;
}
