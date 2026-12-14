import { ChangeDetectionStrategy, Component, model } from '@angular/core';

/** Toggle chip for multi-select filters (aria-pressed). */
@Component({
  selector: 'button[v-chip]',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<ng-content />`,
  host: {
    type: 'button',
    class: 'v-chip',
    '[attr.aria-pressed]': 'pressed()',
    '(click)': 'pressed.set(!pressed())',
  },
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: var(--space-1);
      min-height: 2.25rem;
      padding: 0 var(--space-3);
      border: 1px solid var(--color-border-strong);
      border-radius: var(--radius-pill);
      background: var(--color-surface);
      color: var(--color-ink);
      font-size: var(--text-sm);
      font-weight: var(--weight-medium);
      cursor: pointer;
      position: relative;
    }
    :host::after {
      content: '';
      position: absolute;
      inset: -4px 0;
    }
    :host(:hover) {
      background: var(--color-surface-sunken);
    }
    :host([aria-pressed='true']) {
      background: var(--color-surface-inverse);
      border-color: var(--color-surface-inverse);
      color: var(--color-ink-inverse);
    }
  `,
})
export class Chip {
  readonly pressed = model(false);
}
