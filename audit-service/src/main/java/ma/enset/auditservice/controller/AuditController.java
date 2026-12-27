package ma.enset.auditservice.controller;

import ma.enset.auditservice.entities.AuditEntry;
import ma.enset.auditservice.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasRole('CONSEILLER')")
public class AuditController {
    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping
    public List<AuditEntry> all() {
        return service.findAll();
    }

    @GetMapping("/{reference}")
    public List<AuditEntry> byReference(@PathVariable String reference) {
        return service.findByReference(reference);
    }
}
