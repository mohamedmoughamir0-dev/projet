import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideMarkdown } from 'ngx-markdown';
import {
  createInterceptorCondition,
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  includeBearerTokenInterceptor,
  provideKeycloak,
} from 'keycloak-angular';

import { routes } from './app.routes';
import { loadingInterceptor } from './interceptors/loading-interceptor';

// Le token Keycloak n'est ajouté qu'aux requêtes envoyées à la gateway
const gatewayCondition = createInterceptorCondition({
  urlPattern: /^(http:\/\/localhost:9999)(\/.*)?$/i,
  bearerPrefix: 'Bearer',
});

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideKeycloak({
      config: { url: 'http://localhost:8180', realm: 'ebank', clientId: 'ebank-angular' },
      initOptions: { onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false },
    }),
    { provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: [gatewayCondition] },
    provideRouter(routes),
    provideHttpClient(withInterceptors([includeBearerTokenInterceptor, loadingInterceptor])),
    provideMarkdown(),
  ],
};
