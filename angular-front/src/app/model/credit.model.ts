export interface CreditRequest {
  id: number;
  reference: string;
  clientId: string;
  clientName: string;
  amount: number;
  durationMonths: number;
  status: 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';
  channel: 'ANGULAR' | 'TELEGRAM';
  decisionReason?: string;
  decidedBy?: string;
  createdAt: string;
  decidedAt?: string;
}

export interface DashboardStats {
  totalCount: number;
  pendingCount: number;
  acceptedCount: number;
  refusedCount: number;
  averageDecisionSeconds: number;
}

export interface TelegramLinkStatus {
  linked: boolean;
  telegramChatId?: string;
  linkCode?: string;
  codeExpiresAt?: string;
  linkedAt?: string;
}

export interface CreditNotification {
  id: number;
  eventId: string;
  reference: string;
  clientId: string;
  status: string;
  reason?: string;
  message: string;
  readFlag: boolean;
  createdAt: string;
}

export interface AuditEntry {
  id: number;
  eventId: string;
  eventType: string;
  reference: string;
  clientId: string;
  clientName?: string;
  amount?: number;
  durationMonths?: number;
  status?: string;
  channel?: string;
  decisionReason?: string;
  decidedBy?: string;
  occurredAt: string;
  recordedAt: string;
}
