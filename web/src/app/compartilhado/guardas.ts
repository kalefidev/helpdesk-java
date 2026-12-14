import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Papel } from './auth.service';

export const logadoGuard: CanActivateFn = () =>
  inject(AuthService).logado() || inject(Router).createUrlTree(['/login']);

/** Libera a rota só para os papéis informados; os demais voltam para a lista. */
export const papelGuard =
  (...papeis: Papel[]): CanActivateFn =>
  () => {
    const papel = inject(AuthService).papel();
    return (papel !== null && papeis.includes(papel)) || inject(Router).createUrlTree(['/chamados']);
  };
