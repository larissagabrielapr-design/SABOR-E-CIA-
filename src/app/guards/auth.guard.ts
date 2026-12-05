import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isLogado()) return true;
  return router.createUrlTree(['/login'], {
    queryParams: route.routeConfig?.path === 'checkout' ? { destino: 'checkout' } : {},
  });
};

export const roleGuard: CanActivateFn = (route) => {
  const usuario = inject(AuthService).getUsuarioLogado();
  const roles: string[] = route.data['roles'];
  return usuario && roles.includes(usuario.perfil) ? true : inject(Router).createUrlTree(['/']);
};
