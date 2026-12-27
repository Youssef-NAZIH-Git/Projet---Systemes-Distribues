import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  CreditNotification,
  CreditRequest,
  TelegramLinkStatus,
} from '../model/credit.model';
import { CreditService } from '../services/credit.service';

@Component({
  selector: 'app-client-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './client-credits.html',
})
export class ClientCredits implements OnInit {
  private creditService = inject(CreditService);

  amount: number | null = null;
  durationMonths: number | null = null;
  confirming = false;

  credits = signal<CreditRequest[]>([]);
  notifications = signal<CreditNotification[]>([]);
  telegramStatus = signal<TelegramLinkStatus | null>(null);
  createdReference = signal<string | null>(null);
  errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.errorMessage.set(null);
    this.creditService.getMyCredits().subscribe({
      next: (data) => this.credits.set(data),
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to load credit requests'),
    });
    this.creditService.getMyNotifications().subscribe({
      next: (data) => this.notifications.set(data),
      error: () => {},
    });
    this.creditService.getTelegramLinkStatus().subscribe({
      next: (data) => this.telegramStatus.set(data),
      error: () => {},
    });
  }

  prepareSubmission(): void {
    this.errorMessage.set(null);
    this.createdReference.set(null);
    if (!this.amount || this.amount <= 0 || !this.durationMonths || this.durationMonths <= 0) {
      this.errorMessage.set('Please enter a valid positive amount and duration in months.');
      return;
    }
    this.confirming = true;
  }

  cancelConfirmation(): void {
    this.confirming = false;
  }

  confirmSubmission(): void {
    if (!this.amount || !this.durationMonths) {
      return;
    }
    this.errorMessage.set(null);
    this.creditService.submitCredit(this.amount, this.durationMonths).subscribe({
      next: (created) => {
        this.createdReference.set(created.reference);
        this.amount = null;
        this.durationMonths = null;
        this.confirming = false;
        this.refreshAll();
      },
      error: (err) => {
        this.confirming = false;
        this.errorMessage.set(err?.error?.error ?? 'Failed to submit credit request');
      },
    });
  }

  generateTelegramCode(): void {
    this.errorMessage.set(null);
    this.creditService.generateTelegramCode().subscribe({
      next: (status) => this.telegramStatus.set(status),
      error: (err) => this.errorMessage.set(err?.error?.error ?? 'Failed to generate Telegram code'),
    });
  }

  markRead(id: number): void {
    this.creditService.markNotificationRead(id).subscribe({
      next: () => this.refreshAll(),
      error: () => {},
    });
  }

  statusBadge(status: string): string {
    if (status === 'ACCEPTEE') return 'bg-success';
    if (status === 'REFUSEE') return 'bg-danger';
    return 'bg-warning text-dark';
  }
}
