import { Component, inject } from '@angular/core';
import { HttpClient, HttpDownloadProgressEvent, HttpEventType, HttpParams } from '@angular/common/http';
import { AsyncPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { catchError, map, Observable, of } from 'rxjs';
import { LoadingService } from '../services/loading';
import Keycloak from 'keycloak-js';
import { GATEWAY_URL } from '../config';

export interface BotResponse {
  type: 'SENT' | 'RESPONSE' | 'OTHER' | 'ERROR';
  content?: string;
}

@Component({
  selector: 'app-bot',
  imports: [FormsModule, AsyncPipe, MarkdownComponent],
  templateUrl: './bot.html',
})
export class Bot {
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);

  query = '';
  response$!: Observable<BotResponse>;
  // une mémoire de conversation par utilisateur connecté
  private readonly conversationId =
    'angular-' + ((inject(Keycloak).tokenParsed?.['preferred_username'] as string) ?? 'anonyme');

  // Mode classique : on attend la réponse complète
  askAgent(): void {
    if (!this.query.trim()) return;
    const params = new HttpParams().set('query', this.query).set('conversationId', this.conversationId);
    this.response$ = this.http
      .get(`${GATEWAY_URL}/EBANK-BOT/chat`, { params, responseType: 'text' })
      .pipe(
        map((content): BotResponse => ({ type: 'RESPONSE', content })),
        catchError((err) => of<BotResponse>({ type: 'ERROR', content: err.statusText || err.message })),
      );
  }

  // Mode streaming : on affiche la réponse au fur et à mesure qu'elle arrive
  askAgentStream(): void {
    if (!this.query.trim()) return;
    const params = new HttpParams().set('query', this.query).set('conversationId', this.conversationId);
    this.response$ = this.http
      .get(`${GATEWAY_URL}/EBANK-BOT/chatStream`, {
        params,
        responseType: 'text',
        observe: 'events',
        reportProgress: true,
      })
      .pipe(
        map((event): BotResponse => {
          switch (event.type) {
            case HttpEventType.Sent:
              return { type: 'SENT' };
            case HttpEventType.DownloadProgress:
              return { type: 'RESPONSE', content: (event as HttpDownloadProgressEvent).partialText };
            case HttpEventType.Response:
              return { type: 'RESPONSE', content: event.body ?? '' };
            default:
              return { type: 'OTHER' };
          }
        }),
        catchError((err) => of<BotResponse>({ type: 'ERROR', content: err.statusText || err.message })),
      );
  }
}
