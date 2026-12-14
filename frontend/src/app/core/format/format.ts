import { Pipe, PipeTransform, inject } from '@angular/core';
import { AuthStore } from '../auth/auth.store';

const KM_PER_MILE = 1.609344;

export interface FormattedValue {
  value: string;
  unit: string;
}

/** Splits values into number and unit so templates can style the unit smaller. */
export function formatDistanceKm(km: number, miles: boolean, decimals?: number): FormattedValue {
  const v = miles ? km / KM_PER_MILE : km;
  const d = decimals ?? (v < 10 ? 1 : 0);
  return { value: formatNumber(v, d), unit: miles ? 'mi' : 'km' };
}

export function formatDuration(seconds: number): string {
  const totalMin = Math.max(0, Math.round(seconds / 60));
  const h = Math.floor(totalMin / 60);
  const m = totalMin % 60;
  if (h === 0) return `${m} min`;
  return m === 0 ? `${h} h` : `${h} h ${m} min`;
}

export function formatNumber(v: number, decimals = 0): string {
  return new Intl.NumberFormat('en-GB', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(v);
}

export function formatMoney(v: number, currency: string): string {
  return new Intl.NumberFormat('en-GB', { style: 'currency', currency }).format(v);
}

export function formatClock(iso: string): string {
  return new Intl.DateTimeFormat('en-GB', { hour: '2-digit', minute: '2-digit' }).format(
    new Date(iso),
  );
}

export function formatDate(iso: string): string {
  return new Intl.DateTimeFormat('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(iso));
}

/** Distance in the user's unit. `{{ 512.3 | distance }}` gives "512 km" or "318 mi". */
@Pipe({ name: 'distance' })
export class DistancePipe implements PipeTransform {
  private readonly auth = inject(AuthStore);

  transform(
    km: number | null | undefined,
    part: 'full' | 'value' | 'unit' = 'full',
    decimals?: number,
  ): string {
    if (km == null) return '';
    const f = formatDistanceKm(km, this.auth.settings()?.unitSystem === 'MI', decimals);
    return part === 'value' ? f.value : part === 'unit' ? f.unit : `${f.value} ${f.unit}`;
  }
}

@Pipe({ name: 'duration' })
export class DurationPipe implements PipeTransform {
  transform(seconds: number | null | undefined): string {
    return seconds == null ? '' : formatDuration(seconds);
  }
}

@Pipe({ name: 'money' })
export class MoneyPipe implements PipeTransform {
  transform(v: number | null | undefined, currency = 'EUR'): string {
    return v == null ? '' : formatMoney(v, currency);
  }
}

@Pipe({ name: 'clock' })
export class ClockPipe implements PipeTransform {
  transform(iso: string | null | undefined): string {
    return iso ? formatClock(iso) : '';
  }
}

@Pipe({ name: 'day' })
export class DayPipe implements PipeTransform {
  transform(iso: string | null | undefined): string {
    return iso ? formatDate(iso) : '';
  }
}

export const FORMAT_PIPES = [DistancePipe, DurationPipe, MoneyPipe, ClockPipe, DayPipe] as const;
