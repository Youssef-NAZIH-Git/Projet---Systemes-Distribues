package ma.enset.creditservice.service;

import ma.enset.creditservice.dto.DashboardStatsDto;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.enums.SubmissionChannel;
import ma.enset.creditservice.events.CreditEvent;
import ma.enset.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class CreditRequestService {
    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public CreditRequestService(
            CreditRequestRepository repository,
            ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CreditRequest submitRequest(
            String clientId,
            String clientName,
            Double amount,
            Integer durationMonths,
            SubmissionChannel channel) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("Client identity is required");
        }
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (durationMonths == null || durationMonths <= 0) {
            throw new IllegalArgumentException("Duration in months must be greater than zero");
        }

        Instant now = Instant.now();
        String reference = "CRD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        CreditRequest saved = repository.save(CreditRequest.builder()
                .reference(reference)
                .clientId(clientId)
                .clientName(clientName != null && !clientName.isBlank() ? clientName : clientId)
                .amount(amount)
                .durationMonths(durationMonths)
                .status(CreditStatus.EN_ATTENTE)
                .channel(channel)
                .createdAt(now)
                .build());

        eventPublisher.publishEvent(new CreditEvent(
                UUID.randomUUID().toString(),
                "CREATED",
                saved.getReference(),
                saved.getClientId(),
                saved.getClientName(),
                saved.getAmount(),
                saved.getDurationMonths(),
                saved.getStatus().name(),
                saved.getChannel().name(),
                null,
                null,
                now
        ));

        return saved;
    }

    @Transactional
    public CreditRequest decide(String reference, String decision, String reason, String advisorId) {
        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Credit request not found: " + reference));

        if (request.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new IllegalStateException("Credit request already decided: " + reference);
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Decision reason is required");
        }

        CreditStatus newStatus;
        if ("ACCEPTEE".equalsIgnoreCase(decision) || "ACCEPT".equalsIgnoreCase(decision)) {
            newStatus = CreditStatus.ACCEPTEE;
        } else if ("REFUSEE".equalsIgnoreCase(decision) || "REFUSE".equalsIgnoreCase(decision)) {
            newStatus = CreditStatus.REFUSEE;
        } else {
            throw new IllegalArgumentException("Decision must be ACCEPTEE or REFUSEE");
        }

        Instant now = Instant.now();
        request.setStatus(newStatus);
        request.setDecisionReason(reason.trim());
        request.setDecidedBy(advisorId);
        request.setDecidedAt(now);

        CreditRequest saved = repository.save(request);

        eventPublisher.publishEvent(new CreditEvent(
                UUID.randomUUID().toString(),
                "DECIDED",
                saved.getReference(),
                saved.getClientId(),
                saved.getClientName(),
                saved.getAmount(),
                saved.getDurationMonths(),
                saved.getStatus().name(),
                saved.getChannel().name(),
                saved.getDecisionReason(),
                saved.getDecidedBy(),
                now
        ));

        return saved;
    }

    public List<CreditRequest> findForClient(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    public List<CreditRequest> findAll(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return repository.findAllByOrderByCreatedAtDesc();
        }
        Instant start = from != null
                ? from.atStartOfDay().toInstant(ZoneOffset.UTC)
                : Instant.EPOCH;
        Instant end = to != null
                ? to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)
                : Instant.now().plus(Duration.ofDays(36500));
        return repository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
    }

    public CreditRequest findByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Credit request not found: " + reference));
    }

    public DashboardStatsDto getDashboardStats(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = findAll(from, to);
        long pending = requests.stream().filter(r -> r.getStatus() == CreditStatus.EN_ATTENTE).count();
        long accepted = requests.stream().filter(r -> r.getStatus() == CreditStatus.ACCEPTEE).count();
        long refused = requests.stream().filter(r -> r.getStatus() == CreditStatus.REFUSEE).count();

        double avgSeconds = requests.stream()
                .filter(r -> r.getDecidedAt() != null && r.getCreatedAt() != null)
                .mapToLong(r -> Math.max(0L, Duration.between(r.getCreatedAt(), r.getDecidedAt()).getSeconds()))
                .average()
                .orElse(0.0);

        return new DashboardStatsDto(requests.size(), pending, accepted, refused, avgSeconds);
    }
}
