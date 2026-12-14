import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { Logo, SocMeter } from '../../shared/ui';

/** Two columns on desktop: the form, and a panel that shows what the product does. */
@Component({
  selector: 'v-auth-layout',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, Logo, SocMeter],
  template: `
    <div class="form-side">
      <header>
        <a routerLink="/" class="brand"><v-logo /></a>
      </header>
      <main class="form-wrap">
        <h1>{{ heading() }}</h1>
        @if (lead()) {
          <p class="lead">{{ lead() }}</p>
        }
        <ng-content />
      </main>
      <footer>
        <p class="legal">{{ 'auth.legal' | transloco }}</p>
      </footer>
    </div>
    <aside class="visual" aria-hidden="true">
      <svg class="map" viewBox="0 0 400 520" preserveAspectRatio="xMidYMid slice">
        <path class="road" d="M-20 140 C 120 180, 220 80, 420 150" />
        <path class="road" d="M60 -20 C 90 200, 30 360, 120 560" />
        <path class="road" d="M330 -20 C 300 200, 360 380, 300 560" />
        <path class="route-casing" d="M90 60 C 160 170, 270 210, 240 300 S 150 420, 300 480" />
        <path class="route" d="M90 60 C 160 170, 270 210, 240 300 S 150 420, 300 480" />
        <circle class="stop" cx="246" cy="282" r="11" />
        <circle class="end" cx="300" cy="480" r="8" />
        <circle class="start" cx="90" cy="60" r="8" />
      </svg>
      <div class="card">
        <p class="card-title">{{ 'auth.visual.stop' | transloco }}</p>
        <p class="card-meta">{{ 'auth.visual.meta' | transloco }}</p>
        <v-soc-meter
          compact
          [label]="'auth.visual.charge' | transloco"
          [from]="21"
          [value]="74"
          [reserve]="15"
        />
      </div>
      <p class="claim">{{ 'auth.visual.claim' | transloco }}</p>
    </aside>
  `,
  styleUrl: './auth-layout.scss',
})
export class AuthLayout {
  readonly heading = input.required<string>();
  readonly lead = input<string>();
}
