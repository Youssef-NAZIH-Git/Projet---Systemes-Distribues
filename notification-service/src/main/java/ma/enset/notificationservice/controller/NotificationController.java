package ma.enset.notificationservice.controller;

import ma.enset.notificationservice.entities.CreditNotification;
import ma.enset.notificationservice.service.NotificationService;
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
    public List<CreditNotification> myNotifications(
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId) {
        return service.findForClient(clientId);
    }

    @PatchMapping("/{id}/read")
    public CreditNotification markRead(
            @PathVariable Long id,
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId) {
        return service.markRead(id, clientId);
    }
}
