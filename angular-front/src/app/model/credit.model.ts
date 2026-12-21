export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';
export type Channel = 'ANGULAR' | 'TELEGRAM';

export interface CreditRequest {
  id: number;
  reference: string;
  customerId: number;
  customerUsername?: string;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  channel: Channel;
  createdAt: string;
  decidedAt?: string;
  decisionReason?: string;
  decidedBy?: string;
}

export interface LinkCode {
  code: string;
  expiresAt: string;
  command: string;
}

export interface LinkStatus {
  linked: boolean;
  telegramUsername?: string;
  linkedAt?: string;
}

export const STATUS_LABELS: Record<CreditStatus, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
};

export const STATUS_BADGES: Record<CreditStatus, string> = {
  EN_ATTENTE: 'text-bg-warning',
  ACCEPTEE: 'text-bg-success',
  REFUSEE: 'text-bg-danger',
};

/** Message d'erreur lisible renvoyé par credit-service ({status, message}) ou par HttpClient. */
export function errorMessage(err: any): string {
  if (err?.status === 0) return 'Service injoignable (gateway ou credit-service arrêté).';
  if (err?.status === 401) return 'Session expirée : reconnectez-vous.';
  if (err?.status === 403 && !err?.error?.message) return 'Accès interdit.';
  return err?.error?.message || err?.statusText || err?.message || 'Erreur inconnue';
}
