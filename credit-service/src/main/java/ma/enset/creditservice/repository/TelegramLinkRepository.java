package ma.enset.creditservice.repository;

import ma.enset.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    Optional<TelegramLink> findByClientId(String clientId);
    Optional<TelegramLink> findByTelegramChatId(String telegramChatId);
    Optional<TelegramLink> findByLinkCode(String linkCode);
}
