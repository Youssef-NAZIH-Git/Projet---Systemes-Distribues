package ma.enset.creditservice.controller;

import ma.enset.creditservice.dto.CreateCreditRequestDto;
import ma.enset.creditservice.dto.DashboardStatsDto;
import ma.enset.creditservice.dto.DecisionRequestDto;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.SubmissionChannel;
import ma.enset.creditservice.service.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
    public CreditRequest create(
            @RequestBody CreateCreditRequestDto dto,
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId,
            @RequestHeader(value = "X-Client-Name", required = false) String clientName) {
        return service.submitRequest(clientId, clientName, dto.amount(), dto.durationMonths(), SubmissionChannel.ANGULAR);
    }

    @GetMapping("/my")
    public List<CreditRequest> myRequests(
            @RequestHeader(value = "X-Client-Id", defaultValue = "client1") String clientId) {
        return service.findForClient(clientId);
    }

    @GetMapping
    public List<CreditRequest> allRequests(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(from, to);
    }

    @GetMapping("/dashboard")
    public DashboardStatsDto dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.getDashboardStats(from, to);
    }

    @GetMapping("/{reference}")
    public CreditRequest byReference(@PathVariable String reference) {
        return service.findByReference(reference);
    }

    @PostMapping("/{reference}/decision")
    public CreditRequest decide(
            @PathVariable String reference,
            @RequestBody DecisionRequestDto dto,
            @RequestHeader(value = "X-Advisor-Id", defaultValue = "conseiller1") String advisorId) {
        return service.decide(reference, dto.decision(), dto.reason(), advisorId);
    }
}
