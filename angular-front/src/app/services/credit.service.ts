import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AuditEntry,
  CreditNotification,
  CreditRequest,
  DashboardStats,
  TelegramLinkStatus,
} from '../model/credit.model';

@Injectable({
  providedIn: 'root',
})
export class CreditService {
  private http = inject(HttpClient);
  private readonly gatewayUrl = 'http://localhost:9999';

  submitCredit(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.gatewayUrl}/CREDIT-SERVICE/api/credits`, {
      amount,
      durationMonths,
    });
  }

  getMyCredits(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.gatewayUrl}/CREDIT-SERVICE/api/credits/my`);
  }

  getAllCredits(fromDate?: string, toDate?: string): Observable<CreditRequest[]> {
    let params = new HttpParams();
    if (fromDate) {
      params = params.set('from', fromDate);
    }
    if (toDate) {
      params = params.set('to', toDate);
    }
    return this.http.get<CreditRequest[]>(`${this.gatewayUrl}/CREDIT-SERVICE/api/credits`, { params });
  }

  getDashboard(fromDate?: string, toDate?: string): Observable<DashboardStats> {
    let params = new HttpParams();
    if (fromDate) {
      params = params.set('from', fromDate);
    }
    if (toDate) {
      params = params.set('to', toDate);
    }
    return this.http.get<DashboardStats>(`${this.gatewayUrl}/CREDIT-SERVICE/api/credits/dashboard`, { params });
  }

  decideCredit(reference: string, decision: 'ACCEPTEE' | 'REFUSEE', reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(
      `${this.gatewayUrl}/CREDIT-SERVICE/api/credits/${encodeURIComponent(reference)}/decision`,
      { decision, reason },
    );
  }

  getTelegramLinkStatus(): Observable<TelegramLinkStatus> {
    return this.http.get<TelegramLinkStatus>(`${this.gatewayUrl}/CREDIT-SERVICE/api/telegram-links/me`);
  }

  generateTelegramCode(): Observable<TelegramLinkStatus> {
    return this.http.post<TelegramLinkStatus>(`${this.gatewayUrl}/CREDIT-SERVICE/api/telegram-links/code`, {});
  }

  getMyNotifications(): Observable<CreditNotification[]> {
    return this.http.get<CreditNotification[]>(`${this.gatewayUrl}/NOTIFICATION-SERVICE/api/notifications/my`);
  }

  markNotificationRead(id: number): Observable<CreditNotification> {
    return this.http.patch<CreditNotification>(
      `${this.gatewayUrl}/NOTIFICATION-SERVICE/api/notifications/${id}/read`,
      {},
    );
  }

  getAuditAll(): Observable<AuditEntry[]> {
    return this.http.get<AuditEntry[]>(`${this.gatewayUrl}/AUDIT-SERVICE/api/audit`);
  }

  getAuditByReference(reference: string): Observable<AuditEntry[]> {
    return this.http.get<AuditEntry[]>(
      `${this.gatewayUrl}/AUDIT-SERVICE/api/audit/${encodeURIComponent(reference)}`,
    );
  }
}
