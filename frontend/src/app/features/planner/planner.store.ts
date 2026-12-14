import { Injectable, computed, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Observable, finalize, tap } from 'rxjs';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import {
  ApiError,
  Connector,
  Place,
  PlanRequest,
  PlanResponse,
  Poi,
  Strategy,
  StrategyPlan,
  Trip,
  Vehicle,
} from '../../core/api/models';
import { AuthStore } from '../../core/auth/auth.store';

export type PlanState = 'idle' | 'loading' | 'ready' | 'error';

/** State of one planning session. Provided by the planner page, so it resets when you leave. */
@Injectable()
export class PlannerStore {
  private readonly api = inject(Api);
  private readonly auth = inject(AuthStore);
  private readonly i18n = inject(TranslocoService);

  // Inputs
  readonly origin = signal<Place | null>(null);
  readonly destination = signal<Place | null>(null);
  readonly waypoints = signal<(Place | null)[]>([]);
  readonly vehicles = signal<Vehicle[] | null>(null);
  readonly vehicleId = signal<string | null>(null);
  readonly startSoc = signal(80);
  readonly reserve = signal(15);
  readonly target = signal(80);
  readonly departure = signal<string>(localDateTime(new Date()));
  readonly avoidHighways = signal(false);
  readonly connectors = signal<Connector[]>([]);
  readonly minPowerKw = signal(0);

  // Result
  readonly state = signal<PlanState>('idle');
  readonly result = signal<PlanResponse | null>(null);
  readonly error = signal<ApiError | null>(null);
  readonly strategy = signal<Strategy>('EARLIEST_ARRIVAL');
  readonly selectedStop = signal<number | null>(null);
  readonly saved = signal<Trip | null>(null);
  readonly saving = signal(false);
  /** Places near the stop whose list is open, shown on the map. */
  readonly pois = signal<Poi[]>([]);
  /** The request behind the current result, used when saving. */
  private lastRequest: PlanRequest | null = null;

  readonly vehicle = computed(
    () => this.vehicles()?.find((v) => v.id === this.vehicleId()) ?? null,
  );
  readonly canPlan = computed(() => !!this.origin() && !!this.destination() && !!this.vehicle());
  readonly plan = computed<StrategyPlan | null>(
    () => this.result()?.plans.find((p) => p.strategy === this.strategy()) ?? null,
  );
  /** True when both strategies produced the same stops. */
  readonly samePlans = computed(() => {
    const plans = this.result()?.plans;
    if (!plans || plans.length < 2) return false;
    const key = (p: StrategyPlan) =>
      p.stops.map((s) => `${s.stationId}:${s.departSocPct}`).join('|');
    return key(plans[0]) === key(plans[1]);
  });

  loadVehicles(): void {
    this.api.vehicles().subscribe({
      next: (list) => {
        this.vehicles.set(list);
        const active = list.find((v) => v.active) ?? list[0];
        if (active && !this.vehicleId()) {
          this.vehicleId.set(active.id);
          this.startSoc.set(active.lastSocPct);
        }
      },
      error: () => this.vehicles.set([]),
    });
    const s = this.auth.settings();
    if (s) {
      this.reserve.set(s.defaultReservePct);
      this.target.set(s.defaultChargeTargetPct);
      this.avoidHighways.set(s.avoidHighways);
    }
  }

  selectVehicle(id: string): void {
    this.vehicleId.set(id);
    const v = this.vehicles()?.find((x) => x.id === id);
    if (v) this.startSoc.set(v.lastSocPct);
  }

  swap(): void {
    const o = this.origin();
    this.origin.set(this.destination());
    this.destination.set(o);
  }

  addWaypoint(): void {
    if (this.waypoints().length < 5) this.waypoints.update((w) => [...w, null]);
  }

  setWaypoint(index: number, place: Place | null): void {
    this.waypoints.update((w) => w.map((p, i) => (i === index ? place : p)));
  }

  removeWaypoint(index: number): void {
    this.waypoints.update((w) => w.filter((_, i) => i !== index));
  }

  toggleConnector(c: Connector, on: boolean): void {
    this.connectors.update((list) =>
      on ? [...new Set([...list, c])] : list.filter((x) => x !== c),
    );
  }

  request(): PlanRequest | null {
    const origin = this.origin();
    const destination = this.destination();
    if (!origin || !destination) return null;
    return {
      origin,
      destination,
      waypoints: this.waypoints().filter((w): w is Place => !!w),
      vehicleId: this.vehicleId() ?? undefined,
      startSocPct: this.startSoc(),
      reservePct: this.reserve(),
      chargeTargetPct: this.target(),
      departureAt: new Date(this.departure()).toISOString(),
      avoidHighways: this.avoidHighways(),
      filters: { connectors: this.connectors(), minPowerKw: this.minPowerKw() },
    };
  }

  run(): void {
    const req = this.request();
    if (!req) return;
    this.state.set('loading');
    this.error.set(null);
    this.saved.set(null);
    this.selectedStop.set(null);
    this.pois.set([]);
    this.api.plan(req).subscribe({
      next: (res) => {
        this.lastRequest = req;
        this.result.set(res);
        const recommended = res.plans.find((p) => p.recommended);
        this.strategy.set(recommended?.strategy ?? 'EARLIEST_ARRIVAL');
        this.state.set('ready');
        const vid = this.vehicleId();
        if (vid)
          this.api.updateVehicleSoc(vid, this.startSoc()).subscribe({ error: () => undefined });
      },
      error: (e) => {
        this.error.set(toApiError(e));
        this.state.set('error');
      },
    });
  }

  save(): Observable<Trip> | null {
    if (!this.lastRequest || this.saving()) return null;
    this.saving.set(true);
    return this.api.saveTrip({ plan: this.lastRequest, strategy: this.strategy() }).pipe(
      tap((trip) => this.saved.set(trip)),
      finalize(() => this.saving.set(false)),
    );
  }

  /** Fills the form from a saved trip and plans it again with today's data. */
  openTrip(trip: Trip): void {
    this.origin.set(trip.origin);
    this.destination.set(trip.destination);
    this.waypoints.set(trip.waypoints);
    if (trip.vehicleId && this.vehicles()?.some((v) => v.id === trip.vehicleId)) {
      this.vehicleId.set(trip.vehicleId);
    }
    this.startSoc.set(trip.startSocPct);
    this.reserve.set(trip.reservePct);
    this.strategy.set(trip.strategy);
    this.run();
  }

  errorMessage(): string {
    const e = this.error();
    if (!e) return '';
    const key = `errors.${e.code}`;
    const t = this.i18n.translate(key);
    return t === key ? e.message || this.i18n.translate('errors.UNKNOWN') : t;
  }
}

/** "2026-11-17T08:30" in local time, the format of <input type="datetime-local">. */
export function localDateTime(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}
