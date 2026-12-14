import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { ElevationSample } from '../../../core/api/models';
import { AuthStore } from '../../../core/auth/auth.store';
import { formatDistanceKm, formatNumber } from '../../../core/format/format';

const W = 600;
const H = 120;
const PAD = { top: 12, right: 8, bottom: 22, left: 40 };

/** Elevation along the route with the charging stops marked. Plain SVG, no chart library. */
@Component({
  selector: 'v-elevation-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (chart(); as c) {
      <svg
        [attr.viewBox]="'0 0 ' + w + ' ' + h"
        preserveAspectRatio="none"
        role="img"
        [attr.aria-label]="c.label"
      >
        @for (t of c.yTicks; track t.y) {
          <line
            class="grid"
            [attr.x1]="pad.left"
            [attr.x2]="w - pad.right"
            [attr.y1]="t.y"
            [attr.y2]="t.y"
          />
        }
        <path class="area" [attr.d]="c.area" />
        <path class="line" [attr.d]="c.line" vector-effect="non-scaling-stroke" />
        @for (s of c.stops; track s.n) {
          <line
            class="stop-line"
            [attr.x1]="s.x"
            [attr.x2]="s.x"
            [attr.y1]="pad.top"
            [attr.y2]="h - pad.bottom"
            vector-effect="non-scaling-stroke"
          />
        }
      </svg>
      <div class="labels" aria-hidden="true">
        @for (t of c.yTicks; track t.y) {
          <span class="y" [style.top.%]="(t.y / h) * 100">{{ t.label }}</span>
        }
        @for (t of c.xTicks; track t.x) {
          <span class="x" [style.left.%]="(t.x / w) * 100">{{ t.label }}</span>
        }
        @for (s of c.stops; track s.n) {
          <span class="stop" [style.left.%]="(s.x / w) * 100">{{ s.n }}</span>
        }
      </div>
    }
  `,
  styleUrl: './elevation-chart.scss',
})
export class ElevationChart {
  readonly samples = input<ElevationSample[]>([]);
  readonly stopsKm = input<number[]>([]);

  private readonly auth = inject(AuthStore);
  private readonly i18n = inject(TranslocoService);
  protected readonly w = W;
  protected readonly h = H;
  protected readonly pad = PAD;

  protected readonly chart = computed(() => {
    const s = this.samples();
    if (s.length < 2) return null;
    const maxKm = s[s.length - 1].km || 1;
    const elev = s.map((p) => p.elevation);
    // Small negative values are terrain-model noise at sea level; keep the axis at 0 then.
    const lo =
      Math.floor(Math.max(Math.min(...elev), Math.min(...elev) > -20 ? 0 : -Infinity) / 100) * 100;
    const hi = Math.max(lo + 200, Math.ceil(Math.max(...elev) / 100) * 100);
    const x = (km: number) => PAD.left + (km / maxKm) * (W - PAD.left - PAD.right);
    const y = (e: number) => PAD.top + (1 - (e - lo) / (hi - lo)) * (H - PAD.top - PAD.bottom);
    const pts = s.map((p) => `${x(p.km).toFixed(1)},${y(p.elevation).toFixed(1)}`);
    const line = 'M' + pts.join('L');
    const area = `${line}L${x(maxKm).toFixed(1)},${H - PAD.bottom}L${PAD.left},${H - PAD.bottom}Z`;
    const miles = this.auth.settings()?.unitSystem === 'MI';
    const xTicks = [0, 0.25, 0.5, 0.75, 1].map((f) => {
      const d = formatDistanceKm(maxKm * f, miles, 0);
      return { x: x(maxKm * f), label: f === 0 ? '0' : `${d.value} ${d.unit}` };
    });
    const yTicks = [lo, (lo + hi) / 2, hi].map((e) => ({ y: y(e), label: `${formatNumber(e)} m` }));
    const stops = this.stopsKm().map((km, i) => ({ n: i + 1, x: x(km) }));
    const label = this.i18n.translate('planner.elevation.label', {
      min: formatNumber(Math.min(...elev)),
      max: formatNumber(Math.max(...elev)),
    });
    return { line, area, xTicks, yTicks, stops, label };
  });
}
