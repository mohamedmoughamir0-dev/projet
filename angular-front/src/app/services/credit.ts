import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { CreditRequest, CreditStatus, LinkCode, LinkStatus } from '../model/credit.model';
import { DashboardStats } from '../model/operation.model';

const CREDIT_URL = `${GATEWAY_URL}/CREDIT-SERVICE`;

@Injectable({ providedIn: 'root' })
export class CreditService {
  private http = inject(HttpClient);

  create(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${CREDIT_URL}/credit-requests`, { amount, durationMonths });
  }

  myRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${CREDIT_URL}/credit-requests/me`);
  }

  allRequests(status?: CreditStatus | '', from?: string, to?: string): Observable<CreditRequest[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditRequest[]>(`${CREDIT_URL}/credit-requests`, { params });
  }

  decide(reference: string, decision: 'ACCEPTEE' | 'REFUSEE', reason: string): Observable<CreditRequest> {
    return this.http.put<CreditRequest>(`${CREDIT_URL}/credit-requests/${reference}/decision`, { decision, reason });
  }

  stats(from?: string, to?: string): Observable<DashboardStats> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<DashboardStats>(`${CREDIT_URL}/credit-requests/stats`, { params });
  }

  telegramStatus(): Observable<LinkStatus> {
    return this.http.get<LinkStatus>(`${CREDIT_URL}/telegram/link`);
  }

  generateLinkCode(): Observable<LinkCode> {
    return this.http.post<LinkCode>(`${CREDIT_URL}/telegram/link-code`, {});
  }

  unlinkTelegram(): Observable<void> {
    return this.http.delete<void>(`${CREDIT_URL}/telegram/link`);
  }
}
