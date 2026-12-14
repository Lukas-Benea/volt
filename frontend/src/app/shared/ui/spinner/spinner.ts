import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** Indeterminate progress. Decorative by default; pass a label when it stands alone. */
@Component({
  selector: 'v-spinner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<svg viewBox="0 0 24 24" aria-hidden="true">
      <circle class="track" cx="12" cy="12" r="9" />
      <path class="arc" d="M12 3a9 9 0 0 1 9 9" />
    </svg>
    @if (label()) {
      <span class="visually-hidden">{{ label() }}</span>
    }`,
  host: {
    '[attr.role]': 'label() ? "status" : null',
    '[style.--spinner-size]': 'size()',
  },
  styleUrl: './spinner.scss',
})
export class Spinner {
  readonly label = input<string>();
  readonly size = input('1.25rem');
}
