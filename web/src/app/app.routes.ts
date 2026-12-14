import { Routes } from '@angular/router';
import { logadoGuard } from './compartilhado/guardas';
import { Login } from './login/login';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'chamados', canActivate: [logadoGuard], loadComponent: () => import('./chamados/lista').then((m) => m.Lista) },
  { path: '', pathMatch: 'full', redirectTo: 'chamados' },
  { path: '**', redirectTo: 'chamados' },
];
