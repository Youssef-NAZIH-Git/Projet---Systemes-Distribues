package ma.enset.auditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String clientId;

    private String clientName;

    private Double amount;

    private Integer durationMonths;

    private String status;

    private String channel;

    private String decisionReason;

    private String decidedBy;

    private Instant occurredAt;

    @Column(nullable = false)
    private Instant recordedAt;
}
