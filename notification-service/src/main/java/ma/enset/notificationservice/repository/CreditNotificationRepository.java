package ma.enset.notificationservice.repository;

import ma.enset.notificationservice.entities.CreditNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditNotificationRepository extends JpaRepository<CreditNotification, Long> {
    boolean existsByEventId(String eventId);
    List<CreditNotification> findByClientIdOrderByCreatedAtDesc(String clientId);
}
