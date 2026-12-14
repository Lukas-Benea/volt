import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { formatDistanceKm } from '../../core/format/format';

interface Bar {
  key: string;
  label: string;
  value: number;
  text: string;
}

/** Distance per month for the last twelve months, as simple bars with a text table for screen readers. */
@Component({
  selector: 'v-month-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="bars" aria-hidden="true">
      @for (b of bars(); track b.key) {
        <div class="col">
          <span
            class="bar"
            [style.height.%]="max() ? (b.value / max()) * 100 : 0"
            [class.empty]="!b.value"
          ></span>
          <span class="label">{{ b.label }}</span>
        </div>
      }
    </div>
    <table class="visually-hidden">
      <caption>
        {{
          caption
        }}
      </caption>
      @for (b of bars(); track b.key) {
        <tr>
          <th scope="row">{{ b.key }}</th>
          <td>{{ b.text }}</td>
        </tr>
      }
    </table>
  `,
  styles: `
    .bars {
      display: grid;
      grid-template-columns: repeat(12, 1fr);
      gap: var(--space-1);
      height: 7rem;
    }
    .col {
      display: grid;
      grid-template-rows: 1fr auto;
      gap: var(--space-1);
      min-width: 0;
    }
    .col > .bar {
      align-self: end;
      min-height: 2px;
      border-radius: 3px 3px 0 0;
      background: var(--color-accent);
    }
    .bar.empty {
      background: var(--color-border);
    }
    .label {
      overflow: hidden;
      font-size: var(--text-xs);
      color: var(--color-ink-subtle);
      text-align: center;
      white-space: nowrap;
    }
  `,
})
export class MonthChart {
  readonly months = input<{ month: string; distanceKm: number; trips: number }[]>([]);
  private readonly auth = inject(AuthStore);
  protected readonly caption = inject(TranslocoService).translate('trips.chartCaption');

  protected readonly bars = computed<Bar[]>(() => {
    const byMonth = new Map(this.months().map((m) => [m.month, m.distanceKm]));
    const now = new Date();
    const miles = this.auth.settings()?.unitSystem === 'MI';
    return Array.from({ length: 12 }, (_, i) => {
      const d = new Date(now.getFullYear(), now.getMonth() - 11 + i, 1);
      const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
      const value = byMonth.get(key) ?? 0;
      const f = formatDistanceKm(value, miles, 0);
      return {
        key,
        label: new Intl.DateTimeFormat('en-GB', { month: 'narrow' }).format(d),
        value,
        text: `${f.value} ${f.unit}`,
      };
    });
  });

  protected readonly max = computed(() => Math.max(0, ...this.bars().map((b) => b.value)));
}
