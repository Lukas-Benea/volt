import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, firstValueFrom, tap } from 'rxjs';
import { Api } from '../api/api';
import { AuthResponse, Settings, User } from '../api/models';
import { ThemeService } from '../theme/theme.service';

const TOKEN_KEY = 'volt.token';

interface StoredToken {
  token: string;
  expiresAt: string;
}

/** Login state. The JWT lives in localStorage (see docs/DECISIONS.md D-009). */
@Injectable({ providedIn: 'root' })
export class AuthStore {
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  private readonly theme = inject(ThemeService);

  private readonly stored = signal<StoredToken | null>(readToken());
  readonly user = signal<User | null>(null);

  readonly token = computed(() => this.stored()?.token ?? null);
  readonly isLoggedIn = computed(() => {
    const t = this.stored();
    return !!t && new Date(t.expiresAt).getTime() > Date.now();
  });
  readonly settings = computed<Settings | null>(() => this.user()?.settings ?? null);

  constructor() {
    effect(() => {
      const theme = this.settings()?.theme;
      if (theme)
        this.theme.set(theme === 'SYSTEM' ? 'system' : theme === 'DARK' ? 'dark' : 'light');
    });
  }

  /** Called once on startup: loads the profile if a valid token is stored. */
  async init(): Promise<void> {
    if (!this.isLoggedIn()) {
      this.clear();
      return;
    }
    try {
      this.user.set(await firstValueFrom(this.api.me()));
    } catch {
      this.clear();
    }
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.api.login({ email, password }).pipe(tap((r) => this.accept(r)));
  }

  register(displayName: string, email: string, password: string): Observable<AuthResponse> {
    return this.api.register({ displayName, email, password }).pipe(tap((r) => this.accept(r)));
  }

  setUser(user: User): void {
    this.user.set(user);
  }

  setSettings(settings: Settings): void {
    const u = this.user();
    if (u) this.user.set({ ...u, settings });
  }

  logout(returnUrl?: string): void {
    this.clear();
    void this.router.navigate(['/login'], { queryParams: returnUrl ? { returnUrl } : undefined });
  }

  private accept(r: AuthResponse): void {
    const t = { token: r.token, expiresAt: r.expiresAt };
    try {
      localStorage.setItem(TOKEN_KEY, JSON.stringify(t));
    } catch {
      // Without storage the session lasts until the tab closes.
    }
    this.stored.set(t);
    this.user.set(r.user);
  }

  private clear(): void {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      // ignore
    }
    this.stored.set(null);
    this.user.set(null);
  }
}

function readToken(): StoredToken | null {
  try {
    const raw = localStorage.getItem(TOKEN_KEY);
    return raw ? (JSON.parse(raw) as StoredToken) : null;
  } catch {
    return null;
  }
}
