import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** The Volt³ mark (emerald plate, lightning bolt) with an optional wordmark. */
@Component({
  selector: 'v-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg class="mark" viewBox="0 0 32 32" aria-hidden="true">
      <rect width="32" height="32" rx="7" />
      <path d="M18 5 9 18h6l-2 9 9-13h-6z" />
    </svg>
    @if (wordmark()) {
      <span class="word">Volt<sup>3</sup></span>
    } @else {
      <span class="visually-hidden">Volt³</span>
    }
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: var(--space-2);
      color: var(--color-ink);
    }
    .mark {
      width: var(--logo-size, 2rem);
      height: var(--logo-size, 2rem);
    }
    rect {
      fill: var(--color-accent);
    }
    path {
      fill: var(--color-on-accent);
    }
    .word {
      font-family: var(--font-display);
      font-size: var(--text-xl);
      font-weight: var(--weight-bold);
      line-height: 1;
    }
    sup {
      font-size: 0.55em;
      vertical-align: 0.7em;
    }
  `,
})
export class Logo {
  readonly wordmark = input(true);
}
