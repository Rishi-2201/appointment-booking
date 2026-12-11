import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

/** Only hides screens. The real permission checks are on the backend. */
export const roles = (...allowed: Role[]): CanActivateFn => () => {
  const session = inject(AuthService).session;
  return session && allowed.includes(session.role) ? true : inject(Router).createUrlTree(['/login']);
};
