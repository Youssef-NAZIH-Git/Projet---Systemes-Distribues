package ma.enset.creditservice.service;

import ma.enset.creditservice.dto.TelegramLinkStatusDto;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.repository.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
public class TelegramLinkService {
    private final TelegramLinkRepository repository;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(TelegramLinkRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TelegramLinkStatusDto generateLinkCode(String clientId, String clientName) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(Duration.ofMinutes(10));

        TelegramLink link = repository.findByClientId(clientId)
                .orElseGet(() -> TelegramLink.builder().clientId(clientId).build());

        link.setClientName(clientName != null && !clientName.isBlank() ? clientName : clientId);
        link.setLinkCode(code);
        link.setCodeExpiresAt(expiresAt);

        TelegramLink saved = repository.save(link);
        return toDto(saved);
    }

    public TelegramLinkStatusDto getStatus(String clientId) {
        return repository.findByClientId(clientId)
                .map(this::toDto)
                .orElse(new TelegramLinkStatusDto(false, null, null, null, null));
    }

    @Transactional
    public TelegramLink verifyAndLink(String telegramChatId, String code) {
        if (telegramChatId == null || telegramChatId.isBlank()) {
            throw new IllegalArgumentException("Telegram chat ID is required");
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Link code is required");
        }

        TelegramLink link = repository.findByLinkCode(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid link code"));

        if (link.getCodeExpiresAt() == null || link.getCodeExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Link code has expired");
        }

        repository.findByTelegramChatId(telegramChatId).ifPresent(existing -> {
            if (!existing.getClientId().equals(link.getClientId())) {
                existing.setTelegramChatId(null);
                existing.setLinkedAt(null);
                repository.save(existing);
            }
        });

        link.setTelegramChatId(telegramChatId);
        link.setLinkCode(null);
        link.setCodeExpiresAt(null);
        link.setLinkedAt(Instant.now());
        return repository.save(link);
    }

    public TelegramLink requireLinkedAccount(String telegramChatId) {
        return repository.findByTelegramChatId(telegramChatId)
                .orElseThrow(() -> new IllegalStateException(
                        "Telegram account is not linked. Open your E-Bank Angular space to generate a link code, then send /link <code>."));
    }

    private TelegramLinkStatusDto toDto(TelegramLink link) {
        return new TelegramLinkStatusDto(
                link.getTelegramChatId() != null,
                link.getTelegramChatId(),
                link.getLinkCode(),
                link.getCodeExpiresAt(),
                link.getLinkedAt()
        );
    }
}
