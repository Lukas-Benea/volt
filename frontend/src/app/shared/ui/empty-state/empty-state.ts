import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { LucideDynamicIcon, LucideIcon } from '@lucide/angular';

export type EmptyStateTone = 'neutral' | 'danger';

/** Empty and error placeholder: what is missing, why, and the one thing to do next. */
@Component({
  selector: 'v-empty-state',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideDynamicIcon],
  template: `
    @if (icon(); as ic) {
      <span class="plate"><svg [lucideIcon]="ic" aria-hidden="true"></svg></span>
    }
    <h3 class="title">{{ heading() }}</h3>
    @if (text()) {
      <p class="text">{{ text() }}</p>
    }
    <div class="actions"><ng-content /></div>
  `,
  host: { '[class]': '"v-empty-state v-empty-state--" + tone()' },
  styleUrl: './empty-state.scss',
})
export class EmptyState {
  readonly heading = input.required<string>();
  readonly text = input<string>();
  readonly icon = input<LucideIcon>();
  readonly tone = input<EmptyStateTone>('neutral');
}
