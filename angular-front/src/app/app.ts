import { Component, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import Keycloak from 'keycloak-js';

// Titre affiché dans la barre du haut selon la page
const TITLES: Record<string, string> = {
  '/': 'Accueil',
  '/credits/new': 'Nouvelle demande de crédit',
  '/credits/mine': 'Mes demandes de crédit',
  '/statements': 'Mes relevés',
  '/telegram': 'Lier Telegram',
  '/advisor/dashboard': 'Tableau de bord',
  '/advisor/operations': 'Opérations temps réel',
  '/advisor/requests': 'Demandes de crédit',
  '/advisor/statements': 'Relevés mensuels',
  '/accounts': 'Comptes bancaires',
  '/customers': 'Clients',
  '/bot': 'Assistant IA',
};

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
})
export class App {
  private keycloak = inject(Keycloak);
  private router = inject(Router);

  readonly username = (this.keycloak.tokenParsed?.['preferred_username'] as string) ?? '';
  readonly isClient = this.keycloak.hasRealmRole('CLIENT');
  readonly isAdvisor = this.keycloak.hasRealmRole('CONSEILLER');
  readonly today = new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

  readonly menuOpen = signal(false);
  readonly pageTitle = signal('Accueil');

  constructor() {
    this.router.events.pipe(filter((e) => e instanceof NavigationEnd)).subscribe((e) => {
      const path = (e as NavigationEnd).urlAfterRedirects.split('?')[0];
      this.pageTitle.set(TITLES[path] ?? 'E-Bank');
    });
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
