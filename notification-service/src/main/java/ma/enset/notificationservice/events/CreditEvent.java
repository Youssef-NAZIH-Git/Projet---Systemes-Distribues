package ma.enset.notificationservice.events;

import java.time.Instant;

public record CreditEvent(
        String eventId,
        String eventType,
        String reference,
        String clientId,
        String clientName,
        Double amount,
        Integer durationMonths,
        String status,
        String channel,
        String decisionReason,
        String decidedBy,
        Instant occurredAt
) {
}
