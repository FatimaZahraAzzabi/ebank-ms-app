import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { Home } from './home/home';
import { roleGuard } from './auth/role.guard';
import { CreditNew } from './credits/credit-new';
import { CreditList } from './credits/credit-list';
import { TelegramLink } from './telegram/telegram-link';
import { Notifications } from './notifications/notifications';
import { AdvisorRequests } from './advisor/advisor-requests';
import { AdvisorDashboard } from './advisor/advisor-dashboard';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: BotUi },
  { path: 'credits/new', component: CreditNew, canActivate: [roleGuard('CLIENT')] },
  { path: 'credits/mine', component: CreditList, canActivate: [roleGuard('CLIENT')] },
  { path: 'telegram', component: TelegramLink, canActivate: [roleGuard('CLIENT')] },
  { path: 'notifications', component: Notifications, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor/requests', component: AdvisorRequests, canActivate: [roleGuard('ADVISOR')] },
  { path: 'advisor/dashboard', component: AdvisorDashboard, canActivate: [roleGuard('ADVISOR')] },
];
