import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** Placeholder block while content loads. Hidden from assistive tech; pair with a status text. */
@Component({
  selector: 'v-skeleton',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: '',
  host: {
    'aria-hidden': 'true',
    '[style.width]': 'width()',
    '[style.height]': 'height()',
    '[style.border-radius]': 'radius()',
  },
  styleUrl: './skeleton.scss',
})
export class Skeleton {
  readonly width = input('100%');
  readonly height = input('1rem');
  readonly radius = input('var(--radius-xs)');
}
