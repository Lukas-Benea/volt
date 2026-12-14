import { DestroyRef, Signal, inject, signal } from '@angular/core';

/** True while the media query matches; updates live. Call in an injection context. */
export function mediaQuery(query: string): Signal<boolean> {
  const mql = matchMedia(query);
  const s = signal(mql.matches);
  const listener = (e: MediaQueryListEvent) => s.set(e.matches);
  mql.addEventListener('change', listener);
  inject(DestroyRef).onDestroy(() => mql.removeEventListener('change', listener));
  return s.asReadonly();
}

export const DESKTOP_QUERY = '(min-width: 60rem)';
