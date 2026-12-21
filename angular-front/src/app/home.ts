import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <h4>E-Bank</h4>
    <p>Bonjour {{ username }}.</p>
    @if (isClient) {
      <a class="btn btn-primary me-2" routerLink="/credits/new"><i class="bi bi-plus-circle"></i> Nouvelle demande de crédit</a>
      <a class="btn btn-outline-primary me-2" routerLink="/credits/mine">Mes demandes</a>
      <a class="btn btn-outline-secondary" routerLink="/telegram"><i class="bi bi-telegram"></i> Lier Telegram</a>
    }
    @if (isAdvisor) {
      <a class="btn btn-primary" routerLink="/advisor/requests"><i class="bi bi-list-check"></i> Traiter les demandes</a>
      <a class="btn btn-outline-primary ms-2" routerLink="/accounts">Comptes</a>
      <a class="btn btn-outline-primary ms-2" routerLink="/customers">Clients</a>
      <a class="btn btn-outline-secondary ms-2" routerLink="/bot"><i class="bi bi-robot"></i> Assistant</a>
    }
  `,
})
export class Home {
  private keycloak = inject(Keycloak);
  readonly username = (this.keycloak.tokenParsed?.['preferred_username'] as string) ?? '';
  readonly isClient = this.keycloak.hasRealmRole('CLIENT');
  readonly isAdvisor = this.keycloak.hasRealmRole('CONSEILLER');
}
