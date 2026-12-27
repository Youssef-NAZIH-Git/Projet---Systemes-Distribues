package ma.enset.creditservice.controller;

import ma.enset.creditservice.dto.CreateCreditRequestDto;
import ma.enset.creditservice.dto.DashboardStatsDto;
import ma.enset.creditservice.dto.DecisionRequestDto;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.SubmissionChannel;
import ma.enset.creditservice.service.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRequestController {
    private final CreditRequestService service;

    public CreditRequestController(CreditRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest create(
            @RequestBody CreateCreditRequestDto dto,
            @AuthenticationPrincipal Jwt jwt) {
        String clientId = extractUsername(jwt);
        String clientName = extractDisplayName(jwt, clientId);
        return service.submitRequest(clientId, clientName, dto.amount(), dto.durationMonths(), SubmissionChannel.ANGULAR);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> myRequests(@AuthenticationPrincipal Jwt jwt) {
        return service.findForClient(extractUsername(jwt));
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditRequest> allRequests(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(from, to);
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('CONSEILLER')")
    public DashboardStatsDto dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.getDashboardStats(from, to);
    }

    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public CreditRequest byReference(
            @PathVariable String reference,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        CreditRequest request = service.findByReference(reference);
        boolean isAdvisor = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()));
        if (!isAdvisor && !request.getClientId().equals(extractUsername(jwt))) {
            throw new AccessDeniedException("Access denied");
        }
        return request;
    }

    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditRequest decide(
            @PathVariable String reference,
            @RequestBody DecisionRequestDto dto,
            @AuthenticationPrincipal Jwt jwt) {
        return service.decide(reference, dto.decision(), dto.reason(), extractUsername(jwt));
    }

    private String extractUsername(Jwt jwt) {
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred != null && !preferred.isBlank() ? preferred : jwt.getSubject();
    }

    private String extractDisplayName(Jwt jwt, String fallback) {
        String name = jwt.getClaimAsString("name");
        return name != null && !name.isBlank() ? name : fallback;
    }
}
