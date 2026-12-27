package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String clientId;

    private String clientName;

    @Column(unique = true)
    private String telegramChatId;

    private String linkCode;

    private Instant codeExpiresAt;

    private Instant linkedAt;
}
