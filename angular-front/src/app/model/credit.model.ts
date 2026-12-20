export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REFUSED';

export const STATUS_LABELS: Record<CreditStatus, string> = {
  PENDING: 'En attente',
  ACCEPTED: 'Acceptée',
  REFUSED: 'Refusée',
};

export interface CreditRequest {
  reference: string;
  customerUsername: string;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  channel: 'ANGULAR' | 'TELEGRAM';
  createdAt: string;
  decidedAt?: string | null;
  decisionReason?: string | null;
  decidedBy?: string | null;
}

export interface CreditStats {
  total: number;
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionSeconds: number | null;
}

export interface AppNotification {
  id: number;
  reference: string;
  decision: string;
  message: string;
  createdAt: string;
  readByCustomer: boolean;
}

export interface LinkCode {
  code: string;
  expiresAt: string;
}
