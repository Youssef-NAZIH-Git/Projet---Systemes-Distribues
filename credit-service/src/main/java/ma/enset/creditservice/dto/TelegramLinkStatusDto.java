package ma.enset.creditservice.dto;

import java.time.Instant;

public record TelegramLinkStatusDto(
        boolean linked,
        String telegramChatId,
        String linkCode,
        Instant codeExpiresAt,
        Instant linkedAt
) {
}
