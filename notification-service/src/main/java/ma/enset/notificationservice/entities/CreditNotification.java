package ma.enset.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String clientId;

    @Column(nullable = false)
    private String status;

    private String reason;

    @Column(nullable = false)
    private String message;

    private boolean readFlag;

    @Column(nullable = false)
    private Instant createdAt;
}
