import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../environment';
import { AuthService } from './auth.service';

/** Ajoute le jeton Bearer aux appels vers l'API Gateway. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(environment.gatewayUrl)) {
    return next(req);
  }
  const auth = inject(AuthService);
  return from(auth.freshToken()).pipe(
    switchMap((token) => next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))),
  );
};
