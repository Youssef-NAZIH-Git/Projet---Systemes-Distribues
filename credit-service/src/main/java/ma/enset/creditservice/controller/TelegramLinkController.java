package ma.enset.creditservice.controller;

import ma.enset.creditservice.dto.TelegramLinkStatusDto;
import ma.enset.creditservice.service.TelegramLinkService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/telegram-links")
public class TelegramLinkController {
    private final TelegramLinkService service;

    public TelegramLinkController(TelegramLinkService service) {
        this.service = service;
    }

    @PostMapping("/code")
    @PreAuthorize("hasRole('CLIENT')")
    public TelegramLinkStatusDto generateCode(@AuthenticationPrincipal Jwt jwt) {
        String clientId = extractUsername(jwt);
        String name = jwt.getClaimAsString("name");
        return service.generateLinkCode(clientId, name != null && !name.isBlank() ? name : clientId);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public TelegramLinkStatusDto status(@AuthenticationPrincipal Jwt jwt) {
        return service.getStatus(extractUsername(jwt));
    }

    private String extractUsername(Jwt jwt) {
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred != null && !preferred.isBlank() ? preferred : jwt.getSubject();
    }
}
