import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const base = environment.apiUrl;
  if (!request.url.startsWith(base + '/') || [base + '/auth/login', base + '/auth/register'].includes(request.url)) {
    return next(request);
  }

  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token();
  const autorizada = token ? request.clone({ setHeaders: { Authorization: 'Bearer ' + token } }) : request;
  return next(autorizada).pipe(catchError(error => {
    if (error.status === 401) {
      auth.limparSessao();
      router.navigate(['/login'], { queryParams: router.url.startsWith('/checkout') ? { destino: 'checkout' } : {} });
    }
    return throwError(() => error);
  }));
};
