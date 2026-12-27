import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { JobResult, Statement, StatementDetails } from '../model/statement.model';

const STATEMENT_URL = `${GATEWAY_URL}/STATEMENT-SERVICE/statements`;

@Injectable({ providedIn: 'root' })
export class StatementService {
  private http = inject(HttpClient);

  mine(): Observable<Statement[]> {
    return this.http.get<Statement[]>(`${STATEMENT_URL}/me`);
  }

  all(month?: string): Observable<Statement[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<Statement[]>(STATEMENT_URL, { params });
  }

  details(id: number): Observable<StatementDetails> {
    return this.http.get<StatementDetails>(`${STATEMENT_URL}/${id}`);
  }

  generate(month: string): Observable<JobResult> {
    return this.http.post<JobResult>(`${STATEMENT_URL}/generate`, {}, { params: { month } });
  }

  /** Télécharge le CSV avec le token (un simple lien <a href> n'enverrait pas l'en-tête Authorization). */
  download(statement: Statement): void {
    this.http.get(`${STATEMENT_URL}/${statement.id}/download`, { responseType: 'blob' }).subscribe((blob) => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `releve-${statement.month}-${statement.accountId.substring(0, 8)}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}
