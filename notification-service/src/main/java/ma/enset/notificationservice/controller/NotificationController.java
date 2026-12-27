package ma.enset.notificationservice.controller;

import ma.enset.notificationservice.entities.CreditNotification;
import ma.enset.notificationservice.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditNotification> myNotifications(@AuthenticationPrincipal Jwt jwt) {
        return service.findForClient(extractUsername(jwt));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasRole('CLIENT')")
    public CreditNotification markRead(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.markRead(id, extractUsername(jwt));
    }

    private String extractUsername(Jwt jwt) {
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred != null && !preferred.isBlank() ? preferred : jwt.getSubject();
    }
}
