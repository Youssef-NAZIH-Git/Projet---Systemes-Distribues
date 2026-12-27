package ma.enset.notificationservice.service;

import ma.enset.notificationservice.entities.CreditNotification;
import ma.enset.notificationservice.events.CreditEvent;
import ma.enset.notificationservice.repository.CreditNotificationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final CreditNotificationRepository repository;
    private final ObjectMapper objectMapper;

    public NotificationService(
            CreditNotificationRepository repository,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.credit-events-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void onCreditEvent(String payload) {
        CreditEvent event = objectMapper.readValue(payload, CreditEvent.class);
        if (!"DECIDED".equalsIgnoreCase(event.eventType())) {
            return;
        }
        if (event.eventId() == null || repository.existsByEventId(event.eventId())) {
            return;
        }

        String label = "ACCEPTEE".equalsIgnoreCase(event.status()) ? "acceptee" : "refusee";
        String message = "Votre demande " + event.reference() + " a ete " + label + ". Motif : " + event.decisionReason();

        try {
            repository.save(CreditNotification.builder()
                    .eventId(event.eventId())
                    .reference(event.reference())
                    .clientId(event.clientId())
                    .status(event.status())
                    .reason(event.decisionReason())
                    .message(message)
                    .readFlag(false)
                    .createdAt(event.occurredAt() != null ? event.occurredAt() : Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ignored) {
        }
    }

    public List<CreditNotification> findForClient(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    public CreditNotification markRead(Long id, String clientId) {
        CreditNotification notification = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (!notification.getClientId().equals(clientId)) {
            throw new AccessDeniedException("Access denied");
        }
        notification.setReadFlag(true);
        return repository.save(notification);
    }
}
