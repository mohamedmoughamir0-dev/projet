import { Component, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { catchError, map, Observable, of } from 'rxjs';
import { Account, AccountListState, RequestStatus } from '../model/account.model';
import { LoadingService } from '../services/loading';
import { GATEWAY_URL } from '../config';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe],
  templateUrl: './accounts.html',
})
export class Accounts {
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  accounts$: Observable<AccountListState> = this.http
    .get<Account[]>(`${GATEWAY_URL}/EBANK-SERVICE/accounts`)
    .pipe(
      map((accounts) => ({ accounts, status: RequestStatus.SUCCESS })),
      catchError((err) =>
        of({ status: RequestStatus.ERROR, errorMessage: err.statusText || err.message }),
      ),
    );
}
