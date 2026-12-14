import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { AuthStore } from './auth.store';

/** First URL segments that belong to the logged-in shell. */
const APP_PAGES = new Set(['plan', 'trips', 'garage', 'profile', 'support']);

/**
 * Logged-in users only; others go to login and come back afterwards. Unknown URLs are not
 * matched at all, so a guest sees the 404 page instead of a login form for a page that
 * does not exist.
 */
export const authGuard: CanMatchFn = (_route, segments) => {
  const auth = inject(AuthStore);
  if (auth.isLoggedIn()) return true;
  if (!APP_PAGES.has(segments[0]?.path ?? '')) return false;
  const returnUrl = '/' + segments.map((s) => s.path).join('/');
  return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl } });
};

/** Login and register are pointless when already logged in. */
export const guestGuard: CanMatchFn = () =>
  inject(AuthStore).isLoggedIn() ? inject(Router).createUrlTree(['/plan']) : true;
