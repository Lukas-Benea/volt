import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { Api } from '../../core/api/api';
import { DistancePipe, ClockPipe } from '../../core/format/format';
import { DESKTOP_QUERY, mediaQuery } from '../../shared/browser/breakpoint';
import { Sheet, SheetSnap } from '../../shared/ui';
import { PlannerForm } from './form/planner-form';
import { MapStop, RouteMap } from './map/route-map';
import { PlanResults } from './results/plan-results';
import { PlannerStore } from './planner.store';

/**
 * The planner. Desktop: panel on the left, map on the right. Phone: the map fills the screen
 * and the panel lives in a bottom sheet.
 */
@Component({
  selector: 'v-planner-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslocoPipe, DistancePipe, ClockPipe, Sheet, PlannerForm, PlanResults, RouteMap],
  providers: [PlannerStore],
  templateUrl: './planner.page.html',
  styleUrl: './planner.page.scss',
})
export default class PlannerPage {
  /** `/plan?trip=<id>` reopens a saved trip. */
  readonly trip = input<string>();

  protected readonly store = inject(PlannerStore);
  private readonly api = inject(Api);
  protected readonly desktop = mediaQuery(DESKTOP_QUERY);
  protected readonly snap = signal<SheetSnap>('half');

  protected readonly mapStops = computed<MapStop[]>(
    () =>
      this.store
        .plan()
        ?.stops.map((s) => ({ position: s.position, lat: s.lat, lon: s.lon, name: s.name })) ?? [],
  );
  protected readonly bottomInset = computed(() => (this.desktop() ? 0 : 160));

  constructor() {
    this.store.loadVehicles();

    // Reopen a saved trip once the garage is loaded.
    effect(() => {
      const id = this.trip();
      if (!id || this.store.vehicles() === null) return;
      this.api.trip(id).subscribe({ next: (t) => this.store.openTrip(t) });
    });

    // On phones, collapse the sheet so the route is visible after planning.
    effect(() => {
      if (this.store.state() === 'ready' && !this.desktop()) this.snap.set('peek');
    });
  }

  protected selectStop(index: number): void {
    this.store.selectedStop.set(index);
    if (!this.desktop()) this.snap.set('half');
  }
}
