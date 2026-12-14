import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Envia o JWT nas chamadas à API e volta ao login se o token for recusado. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();
  const comToken = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(comToken).pipe(
    catchError((erro: HttpErrorResponse) => {
      if (erro.status === 401 && token) auth.sair();
      return throwError(() => erro);
    }),
  );
};
