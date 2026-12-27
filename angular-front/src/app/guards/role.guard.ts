import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export function roleGuard(requiredRole: string): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);

    if (!auth.authenticated()) {
      auth.login();
      return false;
    }
    if (!auth.hasRole(requiredRole)) {
      router.navigateByUrl('/');
      return false;
    }
    return true;
  };
}
