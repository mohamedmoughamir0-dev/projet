import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
})
export class App {
  private keycloak = inject(Keycloak);

  readonly username = (this.keycloak.tokenParsed?.['preferred_username'] as string) ?? '';
  readonly isClient = this.keycloak.hasRealmRole('CLIENT');
  readonly isAdvisor = this.keycloak.hasRealmRole('CONSEILLER');

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
