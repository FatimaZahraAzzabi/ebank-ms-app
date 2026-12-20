import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Confort d'affichage uniquement : les droits reels sont appliques par les API (403 cote serveur).
 */
export const roleGuard =
  (role: 'CLIENT' | 'ADVISOR'): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    return auth.hasRole(role) ? true : inject(Router).createUrlTree(['/']);
  };
