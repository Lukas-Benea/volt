import {
  ChangeDetectionStrategy,
  Component,
  booleanAttribute,
  computed,
  input,
} from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';

const SEGMENTS = 20;

type SegmentState = 'empty' | 'filled' | 'existing' | 'low';

/**
 * State of charge drawn like a fuel gauge: 20 segments of 5 %, the reserve zone hatched,
 * the charge target as a tick. With `from`, the charge already in the battery is grey
 * and only what a charging stop adds is green.
 */
@Component({
  selector: 'v-soc-meter',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslocoPipe],
  template: `
    <div class="head">
      <span class="label">{{ label() ?? ('soc.label' | transloco) }}</span>
      <span class="figures value">
        @if (from() !== undefined) {
          <span class="from">{{ from() }}<span class="unit">%</span></span>
          <svg class="arrow" viewBox="0 0 16 16" aria-hidden="true">
            <path d="M2 8h11M9 4l4 4-4 4" />
          </svg>
        }
        {{ clamped() }}<span class="unit">%</span>
      </span>
    </div>
    <div class="track" aria-hidden="true" [style.--reserve]="reserve() + '%'">
      @if (reserve() > 0) {
        <span class="reserve"></span>
      }
      @for (s of segments(); track $index) {
        <span class="seg" [attr.data-state]="s"></span>
      }
      @if (target(); as t) {
        <span class="target" [style.left]="t + '%'"></span>
      }
    </div>
    @if (!compact() && (reserve() > 0 || target())) {
      <div class="legend">
        @if (reserve() > 0) {
          <span class="legend-item"
            ><span class="swatch swatch--reserve"></span
            >{{ 'soc.reserve' | transloco: { value: reserve() } }}</span
          >
        }
        @if (target(); as t) {
          <span class="legend-item"
            ><span class="swatch swatch--target"></span
            >{{ 'soc.target' | transloco: { value: t } }}</span
          >
        }
      </div>
    }
  `,
  host: {
    role: 'meter',
    'aria-valuemin': '0',
    'aria-valuemax': '100',
    '[attr.aria-valuenow]': 'clamped()',
    '[attr.aria-valuetext]': 'valueText()',
    '[attr.aria-label]': 'label() ?? null',
    '[class.is-compact]': 'compact()',
  },
  styleUrl: './soc-meter.scss',
})
export class SocMeter {
  readonly value = input.required<number>();
  readonly reserve = input(0);
  readonly target = input<number>();
  /** Charge level before charging; renders the added part differently. */
  readonly from = input<number>();
  readonly label = input<string>();
  readonly compact = input(false, { transform: booleanAttribute });

  protected readonly clamped = computed(() => Math.round(Math.min(100, Math.max(0, this.value()))));

  protected readonly valueText = computed(() =>
    this.from() !== undefined ? `${this.from()} % to ${this.clamped()} %` : `${this.clamped()} %`,
  );

  protected readonly segments = computed<SegmentState[]>(() => {
    const value = this.clamped();
    const from = this.from();
    const low = value < this.reserve();
    return Array.from({ length: SEGMENTS }, (_, i) => {
      const top = ((i + 1) * 100) / SEGMENTS;
      const reached = value >= top - 100 / SEGMENTS / 2;
      if (!reached) return 'empty';
      if (low) return 'low';
      if (from !== undefined && top - 100 / SEGMENTS / 2 <= from) return 'existing';
      return 'filled';
    });
  });
}
