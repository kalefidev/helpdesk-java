import { Routes } from '@angular/router';
import { logadoGuard, papelGuard } from './compartilhado/guardas';
import { Login } from './login/login';

export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: 'chamados',
    canActivate: [logadoGuard],
    children: [
      { path: '', loadComponent: () => import('./chamados/lista').then((m) => m.Lista) },
      { path: 'novo', canActivate: [papelGuard('SOLICITANTE')], loadComponent: () => import('./chamados/novo').then((m) => m.Novo) },
      { path: ':id', loadComponent: () => import('./chamados/detalhe').then((m) => m.Detalhe) },
    ],
  },
  { path: '', pathMatch: 'full', redirectTo: 'chamados' },
  { path: '**', redirectTo: 'chamados' },
];
