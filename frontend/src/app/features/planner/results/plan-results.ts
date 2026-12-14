import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  viewChildren,
} from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideDownload,
  LucideDynamicIcon,
  LucideInfo,
  LucideLink,
  LucideMountain,
  LucideRouteOff,
  LucideSave,
  LucideThermometer,
  LucideTriangleAlert,
} from '@lucide/angular';
import { Api } from '../../../core/api/api';
import { toApiError } from '../../../core/api/api-error';
import { Strategy } from '../../../core/api/models';
import { ClockPipe, DistancePipe, DurationPipe, MoneyPipe } from '../../../core/format/format';
import { errorText } from '../../../core/forms/form-errors';
import { ToastService } from '../../../core/toast/toast.service';
import { downloadBlob, slug } from '../../../shared/browser/download';
import { Badge, Button, EmptyState, Skeleton, SocMeter, Spinner } from '../../../shared/ui';
import { PlannerStore } from '../planner.store';
import { ElevationChart } from './elevation-chart';
import { StopCard } from './stop-card';

@Component({
  selector: 'v-plan-results',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    ClockPipe,
    DistancePipe,
    DurationPipe,
    MoneyPipe,
    Badge,
    Button,
    EmptyState,
    Skeleton,
    SocMeter,
    Spinner,
    ElevationChart,
    StopCard,
  ],
  templateUrl: './plan-results.html',
  styleUrl: './plan-results.scss',
})
export class PlanResults {
  protected readonly store = inject(PlannerStore);
  private readonly api = inject(Api);
  private readonly toast = inject(ToastService);
  private readonly i18n = inject(TranslocoService);
  private readonly tabs = viewChildren<ElementRef<HTMLButtonElement>>('tab');

  protected readonly icons = {
    save: LucideSave,
    share: LucideLink,
    gpx: LucideDownload,
    warn: LucideTriangleAlert,
    info: LucideInfo,
    off: LucideRouteOff,
    temp: LucideThermometer,
    climb: LucideMountain,
  };

  protected readonly strategies: Strategy[] = ['EARLIEST_ARRIVAL', 'FEWEST_STOPS'];

  protected readonly stopsKm = computed(() => this.store.plan()?.stops.map((s) => s.routeKm) ?? []);
  protected readonly tempEffect = computed(() => {
    const w = this.store.result()?.weather;
    return w ? Math.round((w.consumptionFactor - 1) * 100) : 0;
  });

  protected planFor(s: Strategy) {
    return this.store.result()?.plans.find((p) => p.strategy === s) ?? null;
  }

  protected onTabKey(event: KeyboardEvent, index: number): void {
    if (event.key !== 'ArrowRight' && event.key !== 'ArrowLeft') return;
    event.preventDefault();
    const next =
      (index + (event.key === 'ArrowRight' ? 1 : -1) + this.strategies.length) %
      this.strategies.length;
    this.store.strategy.set(this.strategies[next]);
    this.store.selectedStop.set(null);
    this.tabs()[next]?.nativeElement.focus();
  }

  protected chooseStrategy(s: Strategy): void {
    this.store.strategy.set(s);
    this.store.selectedStop.set(null);
    this.store.pois.set([]);
  }

  protected save(): void {
    const obs = this.store.save();
    obs?.subscribe({
      next: () => this.toast.success(this.i18n.translate('planner.saved')),
      error: (e) => this.toast.error(errorText(toApiError(e), this.i18n)),
    });
  }

  protected share(): void {
    const trip = this.store.saved();
    if (!trip?.id) return;
    this.api.shareTrip(trip.id).subscribe({
      next: async ({ url }) => {
        this.store.saved.set({ ...trip, shareUrl: url });
        try {
          await navigator.clipboard.writeText(url);
          this.toast.success(this.i18n.translate('planner.linkCopied'));
        } catch {
          this.toast.show(url, { duration: 0 });
        }
      },
      error: (e) => this.toast.error(errorText(toApiError(e), this.i18n)),
    });
  }

  protected exportGpx(): void {
    const trip = this.store.saved();
    if (!trip?.id) return;
    this.api.tripGpx(trip.id).subscribe({
      next: (blob) => downloadBlob(blob, slug(trip.title) + '.gpx'),
      error: (e) => this.toast.error(errorText(toApiError(e), this.i18n)),
    });
  }
}
