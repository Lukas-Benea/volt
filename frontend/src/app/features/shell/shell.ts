import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import {
  LucideCar,
  LucideCircleHelp,
  LucideDynamicIcon,
  LucideHistory,
  LucideRoute,
  LucideUserRound,
} from '@lucide/angular';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { Logo } from '../../shared/ui';

/**
 * Frame around the logged-in app: a slim rail on desktop, a tab bar on phones.
 * The planner uses the whole screen on phones, so the tab bar sits under its map.
 */
@Component({
  selector: 'v-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LucideDynamicIcon, TranslocoPipe, Logo],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly auth = inject(AuthStore);
  private readonly router = inject(Router);

  protected readonly icons = {
    plan: LucideRoute,
    trips: LucideHistory,
    garage: LucideCar,
    support: LucideCircleHelp,
    account: LucideUserRound,
  };

  protected readonly nav = [
    { path: '/plan', label: 'nav.plan', icon: LucideRoute },
    { path: '/trips', label: 'nav.trips', icon: LucideHistory },
    { path: '/garage', label: 'nav.garage', icon: LucideCar },
  ];

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      map((e) => (e as NavigationEnd).urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  /** The planner owns the full viewport. */
  protected readonly fullBleed = computed(() => this.url().startsWith('/plan'));

  protected readonly initials = computed(() => {
    const name = this.auth.user()?.displayName ?? '';
    return name
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((p) => p[0]?.toUpperCase())
      .join('');
  });
}
