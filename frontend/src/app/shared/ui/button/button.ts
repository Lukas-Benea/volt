import {
  ChangeDetectionStrategy,
  Component,
  booleanAttribute,
  computed,
  input,
} from '@angular/core';
import { Spinner } from '../spinner/spinner';

export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger';
export type ButtonSize = 'sm' | 'md' | 'lg';

/**
 * Text button for <button> and <a>.
 * `loading` keeps the width, shows a spinner and blocks clicks; the label stays readable for screen readers.
 */
@Component({
  selector: 'button[v-button], a[v-button]',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [Spinner],
  template: `@if (loading()) {
      <v-spinner class="spinner" size="1.125rem" />
    }
    <span class="content"><ng-content /></span>`,
  host: {
    class: 'v-button',
    '[class]': 'classes()',
    '[attr.aria-busy]': 'loading() || null',
    '[attr.aria-disabled]': 'loading() || null',
    '(click)': 'guard($event)',
  },
  styleUrl: './button.scss',
})
export class Button {
  readonly variant = input<ButtonVariant>('primary');
  readonly size = input<ButtonSize>('md');
  readonly loading = input(false, { transform: booleanAttribute });
  readonly block = input(false, { transform: booleanAttribute });

  protected readonly classes = computed(
    () =>
      `v-button v-button--${this.variant()} v-button--${this.size()}` +
      (this.loading() ? ' is-loading' : '') +
      (this.block() ? ' v-button--block' : ''),
  );

  protected guard(event: Event): void {
    if (this.loading()) {
      event.preventDefault();
      event.stopImmediatePropagation();
    }
  }
}

/** Square button holding only an icon. Always needs an aria-label. */
@Component({
  selector: 'button[v-icon-button], a[v-icon-button]',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<ng-content />`,
  host: {
    '[class]': '"v-icon-button v-icon-button--" + variant()',
  },
  styleUrl: './button.scss',
})
export class IconButton {
  readonly variant = input<'ghost' | 'secondary' | 'primary'>('ghost');
}
