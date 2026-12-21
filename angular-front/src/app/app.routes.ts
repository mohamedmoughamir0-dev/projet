import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Customers } from './customers/customers';
import { Bot } from './bot/bot';
import { Home } from './home';
import { roleGuard } from './auth/role.guard';
import { CreditNew } from './credit/credit-new/credit-new';
import { MyCredits } from './credit/my-credits/my-credits';
import { TelegramLinkPage } from './credit/telegram-link/telegram-link';
import { AdvisorRequests } from './credit/advisor-requests/advisor-requests';

export const routes: Routes = [
  { path: '', component: Home },
  // espace conseiller : comptes, clients et chatbot généraliste (données de tous les clients)
  { path: 'accounts', component: Accounts, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'customers', component: Customers, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'bot', component: Bot, canActivate: [roleGuard('CONSEILLER')] },
  // espace client
  { path: 'credits/new', component: CreditNew, canActivate: [roleGuard('CLIENT')] },
  { path: 'credits/mine', component: MyCredits, canActivate: [roleGuard('CLIENT')] },
  { path: 'telegram', component: TelegramLinkPage, canActivate: [roleGuard('CLIENT')] },
  // espace conseiller
  { path: 'advisor/requests', component: AdvisorRequests, canActivate: [roleGuard('CONSEILLER')] },
  { path: '**', redirectTo: '' },
];
