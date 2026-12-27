package ma.enset.auditservice.repository;

import ma.enset.auditservice.entities.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, Long> {
    boolean existsByEventId(String eventId);
    List<AuditEntry> findByReferenceOrderByOccurredAtAsc(String reference);
    List<AuditEntry> findAllByOrderByOccurredAtDesc();
}
