package ma.enset.auditservice.service;

import ma.enset.auditservice.entities.AuditEntry;
import ma.enset.auditservice.events.CreditEvent;
import ma.enset.auditservice.repository.AuditEntryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;

@Service
public class AuditService {
    private final AuditEntryRepository repository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditEntryRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.credit-events-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void onCreditEvent(String payload) {
        CreditEvent event = objectMapper.readValue(payload, CreditEvent.class);
        if (event.eventId() == null || repository.existsByEventId(event.eventId())) {
            return;
        }

        try {
            repository.save(AuditEntry.builder()
                    .eventId(event.eventId())
                    .eventType(event.eventType())
                    .reference(event.reference())
                    .clientId(event.clientId())
                    .clientName(event.clientName())
                    .amount(event.amount())
                    .durationMonths(event.durationMonths())
                    .status(event.status())
                    .channel(event.channel())
                    .decisionReason(event.decisionReason())
                    .decidedBy(event.decidedBy())
                    .occurredAt(event.occurredAt() != null ? event.occurredAt() : Instant.now())
                    .recordedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ignored) {
        }
    }

    public List<AuditEntry> findAll() {
        return repository.findAllByOrderByOccurredAtDesc();
    }

    public List<AuditEntry> findByReference(String reference) {
        return repository.findByReferenceOrderByOccurredAtAsc(reference);
    }
}
