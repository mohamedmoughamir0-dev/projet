export type OperationType = 'DEBIT' | 'CREDIT';

export interface AccountOperation {
  id: number;
  accountId: string;
  customerId: number;
  operationDate: string;
  type: OperationType;
  amount: number;
  balanceAfter: number;
  description?: string;
}

/** Indicateurs d'un compte sur la période en cours (calculés par Kafka Streams). */
export interface AccountStats {
  accountId: string;
  operations: number;
  totalDebit: number;
  totalCredit: number;
}

export interface AnalyticsSnapshot {
  timestamp: number;
  windowSeconds: number;
  totalOperations: number;
  totalDebit: number;
  totalCredit: number;
  accounts: AccountStats[];
}

/** Tableau de bord conseiller (credit-service). */
export interface DashboardStats {
  total: number;
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionSeconds: number | null;
  byChannel: { ANGULAR: number; TELEGRAM: number };
  from?: string;
  to?: string;
}
