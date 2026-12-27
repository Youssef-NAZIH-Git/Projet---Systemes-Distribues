import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuditEntry, CreditRequest, DashboardStats } from '../model/credit.model';
import { CreditService } from '../services/credit.service';

@Component({
  selector: 'app-advisor-dashboard',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './advisor-dashboard.html',
})
export class AdvisorDashboard implements OnInit {
  private creditService = inject(CreditService);

  fromDate = '';
  toDate = '';
  auditSearchRef = '';
  reasons: Record<string, string> = {};

  credits = signal<CreditRequest[]>([]);
  stats = signal<DashboardStats | null>(null);
  auditEntries = signal<AuditEntry[]>([]);
  selectedAuditRef = signal<string | null>(null);
  errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.loadData();
    this.loadAllAudit();
  }

  loadData(): void {
    this.errorMessage.set(null);
    const from = this.fromDate || undefined;
    const to = this.toDate || undefined;

    this.creditService.getAllCredits(from, to).subscribe({
      next: (data) => this.credits.set(data),
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to load credit requests'),
    });

    this.creditService.getDashboard(from, to).subscribe({
      next: (data) => this.stats.set(data),
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to load dashboard stats'),
    });
  }

  resetFilter(): void {
    this.fromDate = '';
    this.toDate = '';
    this.loadData();
  }

  decide(reference: string, decision: 'ACCEPTEE' | 'REFUSEE'): void {
    const reason = (this.reasons[reference] ?? '').trim();
    if (!reason) {
      this.errorMessage.set('Please enter a decision reason before confirming.');
      return;
    }
    this.errorMessage.set(null);
    this.creditService.decideCredit(reference, decision, reason).subscribe({
      next: () => {
        delete this.reasons[reference];
        this.loadData();
        if (this.selectedAuditRef() === reference) {
          this.loadAuditForReference(reference);
        } else {
          this.loadAllAudit();
        }
      },
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to record decision'),
    });
  }

  loadAllAudit(): void {
    this.selectedAuditRef.set(null);
    this.creditService.getAuditAll().subscribe({
      next: (data) => this.auditEntries.set(data),
      error: () => {},
    });
  }

  loadAuditForReference(reference: string): void {
    const ref = reference.trim();
    if (!ref) {
      this.loadAllAudit();
      return;
    }
    this.auditSearchRef = ref;
    this.selectedAuditRef.set(ref);
    this.creditService.getAuditByReference(ref).subscribe({
      next: (data) => this.auditEntries.set(data),
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to load audit log'),
    });
  }

  formatDuration(seconds: number | undefined): string {
    if (!seconds || seconds <= 0) {
      return '0s';
    }
    if (seconds < 60) {
      return `${Math.round(seconds)}s`;
    }
    const mins = Math.floor(seconds / 60);
    const rem = Math.round(seconds % 60);
    if (mins < 60) {
      return `${mins}m ${rem}s`;
    }
    const hours = Math.floor(mins / 60);
    return `${hours}h ${mins % 60}m`;
  }

  statusBadge(status: string | undefined): string {
    if (status === 'ACCEPTEE') return 'bg-success';
    if (status === 'REFUSEE') return 'bg-danger';
    return 'bg-warning text-dark';
  }
}
