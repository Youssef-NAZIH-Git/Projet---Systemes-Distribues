package ma.enset.creditservice.controller;

import ma.enset.creditservice.dto.TelegramLinkStatusDto;
import ma.enset.creditservice.service.TelegramLinkService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/telegram-links")
public class TelegramLinkController {
    private final TelegramLinkService service;

    public TelegramLinkController(TelegramLinkService service) {
        this.service = service;
    }

    @PostMapping("/code")
    public TelegramLinkStatusDto generateCode(
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId,
            @RequestHeader(value = "X-Client-Name", required = false) String clientName) {
        return service.generateLinkCode(clientId, clientName);
    }

    @GetMapping("/me")
    public TelegramLinkStatusDto status(
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId) {
        return service.getStatus(clientId);
    }
}
