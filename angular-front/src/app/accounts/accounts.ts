import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, map, Observable, of } from 'rxjs';
import { Account, AccountListState, RequestStatus } from '../model/account.model';
import { AccountOperation, OperationType } from '../model/operation.model';
import { errorMessage } from '../model/credit.model';
import { LoadingService } from '../services/loading';
import { EbankService } from '../services/ebank';
import { GATEWAY_URL } from '../config';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe, FormsModule],
  templateUrl: './accounts.html',
})
export class Accounts {
  private http = inject(HttpClient);
  private ebank = inject(EbankService);
  public loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  accounts$!: Observable<AccountListState>;

  // compte sélectionné : historique et saisie d'une opération
  selected = signal<Account | null>(null);
  operations = signal<AccountOperation[]>([]);
  opType: OperationType = 'CREDIT';
  opAmount: number | null = null;
  opDescription = '';
  message = signal('');
  error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.accounts$ = this.http.get<Account[]>(`${GATEWAY_URL}/EBANK-SERVICE/accounts`).pipe(
      map((accounts) => ({ accounts, status: RequestStatus.SUCCESS })),
      catchError((err) => of({ status: RequestStatus.ERROR, errorMessage: err.statusText || err.message })),
    );
  }

  select(account: Account): void {
    this.selected.set(account);
    this.message.set('');
    this.error.set('');
    this.loadOperations();
  }

  loadOperations(): void {
    const account = this.selected();
    if (!account?.id) return;
    this.ebank.operations(account.id).subscribe({
      next: (ops) => this.operations.set(ops),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  addOperation(): void {
    const account = this.selected();
    if (!account?.id || !this.opAmount || this.opAmount <= 0) {
      this.error.set('Saisissez un montant positif.');
      return;
    }
    this.error.set('');
    this.ebank.addOperation(account.id, this.opType, this.opAmount, this.opDescription).subscribe({
      next: (op) => {
        this.message.set(`${op.type === 'DEBIT' ? 'Débit' : 'Crédit'} de ${op.amount} enregistré. Nouveau solde : ${op.balanceAfter}.`);
        this.opAmount = null;
        this.opDescription = '';
        this.selected.set({ ...account, balance: op.balanceAfter });
        this.loadOperations();
        this.load();
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
