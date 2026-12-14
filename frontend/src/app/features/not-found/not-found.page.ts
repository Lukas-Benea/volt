import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { Button } from '../../shared/ui';

@Component({
  selector: 'v-not-found-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, TranslocoPipe, Button],
  template: `
    <main class="page">
      <svg class="sign" viewBox="0 0 120 120" aria-hidden="true">
        <rect x="6" y="6" width="108" height="108" rx="14" />
        <path class="road" d="M60 98V48" />
        <path class="bar" d="M34 36h52" />
      </svg>
      <p class="code figures">404</p>
      <h1>{{ 'notFound.title' | transloco }}</h1>
      <p class="body">{{ 'notFound.body' | transloco }}</p>
      <a v-button routerLink="/">{{ 'notFound.action' | transloco }}</a>
    </main>
  `,
  styles: `
    .page {
      display: grid;
      justify-items: start;
      align-content: center;
      gap: var(--space-4);
      min-height: 100dvh;
      max-width: 36rem;
      margin: 0 auto;
      padding: var(--space-8) var(--space-6);
    }
    .sign {
      width: 4.5rem;
      height: 4.5rem;
      margin-bottom: var(--space-2);
      rect {
        fill: var(--color-accent);
      }
      path {
        stroke: var(--color-on-accent);
        stroke-linecap: round;
        fill: none;
      }
      .road {
        stroke-width: 12;
      }
      .bar {
        stroke-width: 14;
      }
    }
    .code {
      font-size: var(--text-xl);
      font-weight: var(--weight-semibold);
      color: var(--color-ink-subtle);
    }
    .body {
      color: var(--color-ink-muted);
    }
  `,
})
export default class NotFoundPage {}
