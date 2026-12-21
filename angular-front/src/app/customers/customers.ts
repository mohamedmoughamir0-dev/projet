import { Component, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AsyncPipe } from '@angular/common';
import { catchError, map, Observable, of } from 'rxjs';
import { RequestStatus } from '../model/account.model';
import { Customer, CustomerListState } from '../model/customer.model';
import { LoadingService } from '../services/loading';
import { GATEWAY_URL } from '../config';

@Component({
  selector: 'app-customers',
  imports: [AsyncPipe],
  templateUrl: './customers.html',
})
export class Customers {
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  customers$: Observable<CustomerListState> = this.http
    .get<Customer[]>(`${GATEWAY_URL}/CUSTOMER-SERVICE/customers`)
    .pipe(
      map((customers) => ({ customers, status: RequestStatus.SUCCESS })),
      catchError((err) =>
        of({ status: RequestStatus.ERROR, errorMessage: err.statusText || err.message }),
      ),
    );
}
