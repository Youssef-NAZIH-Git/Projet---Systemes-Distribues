package ma.enset.notificationservice.service;

import ma.enset.notificationservice.entities.CreditNotification;
import ma.enset.notificationservice.events.CreditEvent;
import ma.enset.notificationservice.repository.CreditNotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private CreditNotificationRepository repository;
    private ObjectMapper objectMapper;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(CreditNotificationRepository.class);
        objectMapper = new ObjectMapper();
        service = new NotificationService(repository, objectMapper);
    }

    @Test
    void ignoresDuplicateEventId() {
        CreditEvent event = new CreditEvent(
                "evt-1",
                "DECIDED",
                "CRD-11112222",
                "client1",
                "Youssef",
                30000.0,
                12,
                "ACCEPTEE",
                "TELEGRAM",
                "Dossier complet",
                "conseiller1",
                Instant.now()
        );
        String json = objectMapper.writeValueAsString(event);

        when(repository.existsByEventId("evt-1")).thenReturn(false).thenReturn(true);

        service.onCreditEvent(json);
        service.onCreditEvent(json);

        verify(repository, times(1)).save(any(CreditNotification.class));
    }

    @Test
    void ignoresCreatedEvents() {
        CreditEvent event = new CreditEvent(
                "evt-2",
                "CREATED",
                "CRD-11112222",
                "client1",
                "Youssef",
                30000.0,
                12,
                "EN_ATTENTE",
                "ANGULAR",
                null,
                null,
                Instant.now()
        );
        String json = objectMapper.writeValueAsString(event);

        service.onCreditEvent(json);

        verify(repository, never()).save(any(CreditNotification.class));
    }
}
