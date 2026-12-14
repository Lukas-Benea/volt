import { SampleTrip } from './sample-trip';

/** What the page shows at one point of the scroll-driven drive. */
export interface DriveState {
  km: number;
  elevation: number;
  soc: number;
  /** Index of the stop being charged at, or -1 while driving. */
  charging: number;
  /** Seconds since departure, including charging and the planned overhead per stop. */
  elapsed: number;
  /** Index of the last stop reached (-1 before the first). */
  reached: number;
  arrived: boolean;
}

type Segment =
  | { kind: 'drive'; from: number; to: number; weight: number }
  | { kind: 'charge'; stop: number; weight: number }
  | { kind: 'hold'; weight: number };

/**
 * Splits scroll progress (0..1) into driving and charging. Driving gets scroll in proportion to
 * distance; each stop gets a fixed share so the charging curve has room to be seen. The
 * second stop is the longer pause because it is the one that arrives at the reserve.
 */
export class Drive {
  private readonly segments: Segment[];
  private readonly total: number;
  private readonly overheadPerStop: number;

  constructor(private readonly trip: SampleTrip) {
    const stops = trip.stops;
    const driveShare = 0.72;
    const chargeShares = stops.map((_, i) => (i === stops.length - 1 ? 0.12 : 0.07));
    const segs: Segment[] = [{ kind: 'hold', weight: 0.03 }];
    let from = 0;
    stops.forEach((s, i) => {
      segs.push({
        kind: 'drive',
        from,
        to: s.km,
        weight: ((s.km - from) / trip.distanceKm) * driveShare,
      });
      segs.push({ kind: 'charge', stop: i, weight: chargeShares[i] });
      from = s.km;
    });
    segs.push({
      kind: 'drive',
      from,
      to: trip.distanceKm,
      weight: ((trip.distanceKm - from) / trip.distanceKm) * driveShare,
    });
    segs.push({ kind: 'hold', weight: 0.04 });
    this.segments = segs;
    this.total = segs.reduce((a, s) => a + s.weight, 0);
    this.overheadPerStop =
      (trip.totalSeconds - trip.driveSeconds - trip.chargeSeconds) / Math.max(1, stops.length);
  }

  /** Progress (0..1) at which the drive reaches a stop, for jump links. */
  progressAtStop(index: number): number {
    let acc = 0;
    for (const s of this.segments) {
      if (s.kind === 'charge' && s.stop === index) return (acc + s.weight * 0.35) / this.total;
      acc += s.weight;
    }
    return 0;
  }

  at(progress: number): DriveState {
    const p = Math.min(1, Math.max(0, progress)) * this.total;
    let acc = 0;
    let reached = -1;
    for (const s of this.segments) {
      const end = acc + s.weight;
      const local = s.weight > 0 ? Math.min(1, Math.max(0, (p - acc) / s.weight)) : 1;
      if (p <= end || s === this.segments[this.segments.length - 1]) {
        if (s.kind === 'drive') return this.driving(s.from + (s.to - s.from) * local, reached);
        if (s.kind === 'charge') return this.chargingAt(s.stop, local);
        return acc === 0 ? this.driving(0, -1) : this.driving(this.trip.distanceKm, reached);
      }
      if (s.kind === 'charge') reached = s.stop;
      acc = end;
    }
    return this.driving(this.trip.distanceKm, reached);
  }

  private driving(km: number, reached: number): DriveState {
    const t = this.trip;
    const [elevation, soc] = this.sample(km);
    const before = t.stops.filter((s) => s.km <= km + 1e-6);
    const elapsed =
      (km / t.distanceKm) * t.driveSeconds +
      before.reduce((a, s) => a + s.chargeSeconds + this.overheadPerStop, 0);
    return {
      km,
      elevation,
      soc,
      charging: -1,
      elapsed,
      reached: Math.max(reached, before.length - 1),
      arrived: km >= t.distanceKm - 0.05,
    };
  }

  private chargingAt(index: number, local: number): DriveState {
    const t = this.trip;
    const stop = t.stops[index];
    const seconds = local * stop.chargeSeconds;
    const curve = stop.curve;
    let soc = stop.depart;
    for (let i = 1; i < curve.length; i++) {
      if (curve[i][0] >= seconds) {
        const [t0, s0] = curve[i - 1];
        const [t1, s1] = curve[i];
        soc = s0 + ((s1 - s0) * (seconds - t0)) / Math.max(1, t1 - t0);
        break;
      }
    }
    const before = t.stops.slice(0, index);
    const elapsed =
      (stop.km / t.distanceKm) * t.driveSeconds +
      before.reduce((a, s) => a + s.chargeSeconds + this.overheadPerStop, 0) +
      this.overheadPerStop / 2 +
      seconds;
    return {
      km: stop.km,
      elevation: this.sample(stop.km)[0],
      soc,
      charging: index,
      elapsed,
      reached: index,
      arrived: false,
    };
  }

  /** Elevation and battery at a distance, interpolated between profile samples. */
  private sample(km: number): [number, number] {
    const prof = this.trip.profile;
    let lo = 0;
    let hi = prof.length - 1;
    while (hi - lo > 1) {
      const mid = (lo + hi) >> 1;
      if (prof[mid][0] <= km) lo = mid;
      else hi = mid;
    }
    const a = prof[lo];
    const b = prof[hi];
    const f = b[0] > a[0] ? Math.min(1, Math.max(0, (km - a[0]) / (b[0] - a[0]))) : 0;
    return [a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f];
  }
}

/** SVG path data for the elevation profile in a 1000 x 300 box. */
export function profilePath(
  trip: SampleTrip,
  maxElevation: number,
): { line: string; area: string } {
  const pts = trip.profile.map(
    ([km, elev]) =>
      `${((km / trip.distanceKm) * 1000).toFixed(1)},${(290 - (elev / maxElevation) * 250).toFixed(1)}`,
  );
  const line = 'M' + pts.join('L');
  return { line, area: `${line}L1000,300L0,300Z` };
}

export function elevationY(elevation: number, maxElevation: number): number {
  return 290 - (elevation / maxElevation) * 250;
}
