import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type BadgeTone = 'neutral' | 'accent' | 'success' | 'danger' | 'info' | 'outline';

/** Short status or attribute label. Tone carries meaning, so it never is the only signal. */
@Component({
  selector: 'v-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<ng-content />`,
  host: { '[class]': '"v-badge v-badge--" + tone()' },
  styleUrl: './badge.scss',
})
export class Badge {
  readonly tone = input<BadgeTone>('neutral');
}
