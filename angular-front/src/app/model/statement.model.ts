export interface Statement {
  id: number;
  accountId: string;
  customerId: number;
  month: string;
  openingBalance: number;
  closingBalance: number;
  totalDebit: number;
  totalCredit: number;
  operationsCount: number;
  generatedAt: string;
}

export interface StatementLine {
  id: number;
  operationId: number;
  operationDate: string;
  description?: string;
  type: 'DEBIT' | 'CREDIT';
  amount: number;
  balanceAfter: number;
}

export interface StatementDetails {
  statement: Statement;
  lines: StatementLine[];
}

export interface JobResult {
  executionId: number;
  month: string;
  status: string;
  statementsForMonth: number;
}
