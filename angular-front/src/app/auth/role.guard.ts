import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';

/** Autorise la route seulement si l'utilisateur a le rôle Keycloak demandé (contrôle d'interface : l'API vérifie aussi). */
export const roleGuard = (role: string): CanActivateFn => () => {
  const keycloak = inject(Keycloak);
  const router = inject(Router);
  if (!keycloak.authenticated) {
    keycloak.login();
    return false;
  }
  return keycloak.hasRealmRole(role) ? true : router.parseUrl('/');
};
