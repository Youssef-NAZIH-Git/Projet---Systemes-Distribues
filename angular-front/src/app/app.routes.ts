import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Bot } from './bot/bot';
import { Home } from './home/home';
import { ClientCredits } from './client-credits/client-credits';
import { AdvisorDashboard } from './advisor-dashboard/advisor-dashboard';
import { roleGuard } from './guards/role.guard';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: Bot },
  { path: 'client-credits', component: ClientCredits, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor', component: AdvisorDashboard, canActivate: [roleGuard('CONSEILLER')] },
];
