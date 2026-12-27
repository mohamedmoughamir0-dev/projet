import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';

interface Tile { link: string; icon: string; color: string; title: string; text: string; }

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <div class="eb-hero">
      <span class="badge mb-3">{{ isAdvisor ? 'Espace conseiller' : 'Espace client' }}</span>
      <h2>Bonjour {{ username }} 👋</h2>
      <p>
        @if (isAdvisor) {
          Suivez les demandes de crédit, les opérations en temps réel et les relevés mensuels.
        } @else {
          Déposez une demande de crédit, suivez son statut et consultez vos relevés.
        }
      </p>
    </div>

    <h5 class="mb-3">Accès rapide</h5>
    <div class="row g-3">
      @for (t of tiles; track t.link) {
        <div class="col-sm-6 col-xl-3">
          <a class="action-tile" [routerLink]="t.link">
            <div class="stat-icon" [class]="'stat-' + t.color"><i class="bi" [class]="t.icon"></i></div>
            <strong>{{ t.title }}</strong>
            <span>{{ t.text }}</span>
          </a>
        </div>
      }
    </div>
  `,
  styles: [`
    .stat-blue  { background: rgba(30, 86, 217, .1);  color: #1e56d9; }
    .stat-green { background: rgba(15, 159, 116, .12); color: #0f9f74; }
    .stat-amber { background: rgba(232, 163, 23, .14); color: #b57c00; }
    .stat-red   { background: rgba(214, 69, 69, .1);   color: #d64545; }
  `],
})
export class Home {
  private keycloak = inject(Keycloak);
  readonly username = (this.keycloak.tokenParsed?.['preferred_username'] as string) ?? '';
  readonly isClient = this.keycloak.hasRealmRole('CLIENT');
  readonly isAdvisor = this.keycloak.hasRealmRole('CONSEILLER');

  readonly tiles: Tile[] = this.isAdvisor
    ? [
        { link: '/advisor/dashboard', icon: 'bi-speedometer2', color: 'blue', title: 'Tableau de bord', text: 'Indicateurs des demandes de crédit' },
        { link: '/advisor/requests', icon: 'bi-list-check', color: 'amber', title: 'Traiter les demandes', text: 'Accepter ou refuser les demandes' },
        { link: '/advisor/operations', icon: 'bi-activity', color: 'green', title: 'Opérations temps réel', text: 'Analyse Kafka Streams en direct' },
        { link: '/advisor/statements', icon: 'bi-journal-text', color: 'blue', title: 'Relevés mensuels', text: 'Lancer le job Spring Batch' },
        { link: '/accounts', icon: 'bi-wallet2', color: 'green', title: 'Comptes', text: 'Comptes et opérations bancaires' },
        { link: '/customers', icon: 'bi-people', color: 'blue', title: 'Clients', text: 'Liste des clients' },
        { link: '/bot', icon: 'bi-robot', color: 'amber', title: 'Assistant IA', text: 'Interroger le chatbot' },
      ]
    : [
        { link: '/credits/new', icon: 'bi-plus-circle', color: 'blue', title: 'Demander un crédit', text: 'Déposer une nouvelle demande' },
        { link: '/credits/mine', icon: 'bi-folder2-open', color: 'amber', title: 'Mes demandes', text: 'Suivre le statut de mes demandes' },
        { link: '/statements', icon: 'bi-file-earmark-text', color: 'green', title: 'Mes relevés', text: 'Consulter et télécharger' },
        { link: '/telegram', icon: 'bi-telegram', color: 'blue', title: 'Lier Telegram', text: 'Déposer une demande via le bot' },
      ];
}
