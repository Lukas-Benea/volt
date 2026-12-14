import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  signal,
  effect,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { LucideDynamicIcon, LucideLink2Off, LucideZap } from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { Trip } from '../../core/api/models';
import { DayPipe, DistancePipe, DurationPipe, MoneyPipe } from '../../core/format/format';
import { Badge, Button, EmptyState, Logo, Skeleton, SocMeter } from '../../shared/ui';
import { ElevationChart } from '../planner/results/elevation-chart';
import { MapStop, RouteMap } from '../planner/map/route-map';

/** Read-only view of a shared trip; works without an account. */
@Component({
  selector: 'v-shared-trip-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    DayPipe,
    DistancePipe,
    DurationPipe,
    MoneyPipe,
    Badge,
    Button,
    EmptyState,
    Logo,
    Skeleton,
    SocMeter,
    ElevationChart,
    RouteMap,
  ],
  templateUrl: './shared-trip.page.html',
  styleUrl: './shared-trip.page.scss',
})
export default class SharedTripPage {
  readonly token = input.required<string>();

  private readonly api = inject(Api);
  protected readonly icons = { off: LucideLink2Off, zap: LucideZap };
  protected readonly trip = signal<Trip | null>(null);
  protected readonly missing = signal(false);

  protected readonly stops = computed<MapStop[]>(
    () =>
      this.trip()?.stops.map((s) => ({
        position: s.position,
        lat: s.lat,
        lon: s.lon,
        name: s.name,
      })) ?? [],
  );

  protected readonly stopsKm = computed(
    () => this.trip()?.stops.map((s) => Number(s.routeKm)) ?? [],
  );

  constructor() {
    effect(() => {
      const token = this.token();
      this.api.sharedTrip(token).subscribe({
        next: (t) => this.trip.set(t),
        error: (e) => {
          toApiError(e);
          this.missing.set(true);
        },
      });
    });
  }
}
