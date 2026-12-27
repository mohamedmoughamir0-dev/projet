import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import Keycloak from 'keycloak-js';

/**
 * Lecture d'un flux Server-Sent Events protégé par Keycloak.
 * EventSource (utilisé dans le TP Kafka) ne permet pas d'envoyer l'en-tête Authorization :
 * on lit donc le flux avec fetch() en ajoutant le token.
 */
@Injectable({ providedIn: 'root' })
export class SseService {
  private keycloak = inject(Keycloak);

  stream<T>(url: string): Observable<T> {
    return new Observable<T>((subscriber) => {
      const controller = new AbortController();
      (async () => {
        try {
          await this.keycloak.updateToken(30);
          const response = await fetch(url, {
            headers: { Authorization: `Bearer ${this.keycloak.token}`, Accept: 'text/event-stream' },
            signal: controller.signal,
          });
          if (!response.ok || !response.body) throw new Error(`HTTP ${response.status}`);
          const reader = response.body.getReader();
          const decoder = new TextDecoder();
          let buffer = '';
          while (true) {
            const { value, done } = await reader.read();
            if (done) break;
            buffer += decoder.decode(value, { stream: true }).replace(/\r/g, '');
            let end: number;
            while ((end = buffer.indexOf('\n\n')) >= 0) {
              const block = buffer.slice(0, end);
              buffer = buffer.slice(end + 2);
              const data = block
                .split('\n')
                .filter((line) => line.startsWith('data:'))
                .map((line) => line.slice(5).trim())
                .join('\n');
              if (data) subscriber.next(JSON.parse(data) as T);
            }
          }
          subscriber.complete();
        } catch (e) {
          if (!controller.signal.aborted) subscriber.error(e);
        }
      })();
      return () => controller.abort();
    });
  }
}
