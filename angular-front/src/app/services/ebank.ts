import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { AccountOperation, OperationType } from '../model/operation.model';

const EBANK_URL = `${GATEWAY_URL}/EBANK-SERVICE`;

@Injectable({ providedIn: 'root' })
export class EbankService {
  private http = inject(HttpClient);

  addOperation(accountId: string, type: OperationType, amount: number, description: string): Observable<AccountOperation> {
    return this.http.post<AccountOperation>(`${EBANK_URL}/accounts/${accountId}/operations`, { type, amount, description });
  }

  operations(accountId: string): Observable<AccountOperation[]> {
    return this.http.get<AccountOperation[]>(`${EBANK_URL}/accounts/${accountId}/operations`);
  }

  simulationStatus(): Observable<{ running: boolean }> {
    return this.http.get<{ running: boolean }>(`${EBANK_URL}/simulation`);
  }

  setSimulation(start: boolean): Observable<{ running: boolean }> {
    return this.http.post<{ running: boolean }>(`${EBANK_URL}/simulation/${start ? 'start' : 'stop'}`, {});
  }
}
