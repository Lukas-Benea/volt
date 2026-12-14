import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type CardVariant = 'raised' | 'flat' | 'sunken';

/** Surface for grouped content. Use sparingly: not every block needs a card. */
@Component({
  selector: 'v-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<ng-content />`,
  host: { '[class]': '"v-card v-card--" + variant() + " v-card--pad-" + padding()' },
  styleUrl: './card.scss',
})
export class Card {
  readonly variant = input<CardVariant>('raised');
  readonly padding = input<'none' | 'md' | 'lg'>('md');
}
