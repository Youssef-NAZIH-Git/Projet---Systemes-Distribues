package ma.enset.creditservice.service;

import ma.enset.creditservice.dto.DashboardStatsDto;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.enums.SubmissionChannel;
import ma.enset.creditservice.events.CreditEvent;
import ma.enset.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditRequestServiceTest {
    private CreditRequestRepository repository;
    private ApplicationEventPublisher eventPublisher;
    private CreditRequestService service;

    @BeforeEach
    void setUp() {
        repository = mock(CreditRequestRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new CreditRequestService(repository, eventPublisher);
    }

    @Test
    void submitRequestCreatesPendingAndPublishesEvent() {
        when(repository.save(any(CreditRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditRequest saved = service.submitRequest("client1", "Youssef", 50000.0, 24, SubmissionChannel.ANGULAR);

        assertNotNull(saved.getReference());
        assertTrue(saved.getReference().startsWith("CRD-"));
        assertEquals(CreditStatus.EN_ATTENTE, saved.getStatus());
        assertEquals(SubmissionChannel.ANGULAR, saved.getChannel());
        verify(eventPublisher, times(1)).publishEvent(any(CreditEvent.class));
    }

    @Test
    void decidePreventsChangingAlreadyDecidedRequest() {
        CreditRequest existing = CreditRequest.builder()
                .reference("CRD-12345678")
                .clientId("client1")
                .amount(20000.0)
                .durationMonths(12)
                .status(CreditStatus.ACCEPTEE)
                .channel(SubmissionChannel.TELEGRAM)
                .createdAt(Instant.now())
                .build();
        when(repository.findByReference("CRD-12345678")).thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class, () ->
                service.decide("CRD-12345678", "REFUSEE", "changed mind", "conseiller1"));
    }

    @Test
    void dashboardComputesCountsAndAverageDelay() {
        Instant t0 = Instant.parse("2026-12-01T10:00:00Z");
        CreditRequest r1 = CreditRequest.builder()
                .status(CreditStatus.EN_ATTENTE)
                .channel(SubmissionChannel.ANGULAR)
                .createdAt(t0)
                .build();
        CreditRequest r2 = CreditRequest.builder()
                .status(CreditStatus.ACCEPTEE)
                .channel(SubmissionChannel.TELEGRAM)
                .createdAt(t0)
                .decidedAt(t0.plusSeconds(120))
                .build();
        CreditRequest r3 = CreditRequest.builder()
                .status(CreditStatus.REFUSEE)
                .channel(SubmissionChannel.ANGULAR)
                .createdAt(t0)
                .decidedAt(t0.plusSeconds(60))
                .build();
        when(repository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(r1, r2, r3));

        DashboardStatsDto stats = service.getDashboardStats(null, null);

        assertEquals(3, stats.totalCount());
        assertEquals(1, stats.pendingCount());
        assertEquals(1, stats.acceptedCount());
        assertEquals(1, stats.refusedCount());
        assertEquals(90.0, stats.averageDecisionSeconds(), 0.01);
    }
}
