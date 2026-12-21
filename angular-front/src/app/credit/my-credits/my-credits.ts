import { Component, inject } from '@angular/core';
import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { catchError, map, Observable, of } from 'rxjs';
import { CreditService } from '../../services/credit';
import { CreditRequest, errorMessage, STATUS_BADGES, STATUS_LABELS } from '../../model/credit.model';
import { RequestStatus } from '../../model/account.model';
import { LoadingService } from '../../services/loading';

interface MyCreditsState {
  requests?: CreditRequest[];
  status: RequestStatus;
  errorMessage?: string;
}

@Component({
  selector: 'app-my-credits',
  imports: [AsyncPipe, DatePipe, DecimalPipe],
  templateUrl: './my-credits.html',
})
export class MyCredits {
  private creditService = inject(CreditService);
  public loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;
  protected readonly labels = STATUS_LABELS;
  protected readonly badges = STATUS_BADGES;

  state$!: Observable<MyCreditsState>;

  constructor() {
    this.load();
  }

  load(): void {
    this.state$ = this.creditService.myRequests().pipe(
      map((requests) => ({ requests, status: RequestStatus.SUCCESS })),
      catchError((err) => of({ status: RequestStatus.ERROR, errorMessage: errorMessage(err) })),
    );
  }
}
