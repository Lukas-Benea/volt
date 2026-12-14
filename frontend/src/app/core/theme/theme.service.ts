import { DOCUMENT, Injectable, computed, effect, inject, signal } from '@angular/core';

export type ThemePreference = 'system' | 'light' | 'dark';

const STORAGE_KEY = 'volt.theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly root = inject(DOCUMENT).documentElement;

  readonly preference = signal<ThemePreference>(readStored());
  private readonly systemDark = signal(matchMedia('(prefers-color-scheme: dark)').matches);
  /** The theme actually shown, for things CSS cannot switch (map tiles). */
  readonly isDark = computed(() =>
    this.preference() === 'system' ? this.systemDark() : this.preference() === 'dark',
  );

  constructor() {
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', (e) =>
      this.systemDark.set(e.matches),
    );
    effect(() => {
      const pref = this.preference();
      if (pref === 'system') {
        this.root.removeAttribute('data-theme');
      } else {
        this.root.setAttribute('data-theme', pref);
      }
      try {
        localStorage.setItem(STORAGE_KEY, pref);
      } catch {
        // Storage can be unavailable (private mode); the theme still applies for this session.
      }
    });
  }

  set(pref: ThemePreference): void {
    this.preference.set(pref);
  }
}

function readStored(): ThemePreference {
  try {
    const value = localStorage.getItem(STORAGE_KEY);
    return value === 'light' || value === 'dark' ? value : 'system';
  } catch {
    return 'system';
  }
}
