import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideDownload,
  LucideLink,
  LucideDynamicIcon,
  LucideHistory,
  LucideTrash2,
  LucideWifiOff,
} from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { TripStats, TripSummary } from '../../core/api/models';
import { DayPipe, DistancePipe, DurationPipe, MoneyPipe } from '../../core/format/format';
import { errorText } from '../../core/forms/form-errors';
import { ToastService } from '../../core/toast/toast.service';
import { downloadBlob, slug } from '../../shared/browser/download';
import { Badge, Button, Dialog, EmptyState, IconButton, Skeleton } from '../../shared/ui';
import { MonthChart } from './month-chart';
import { PlacesPanel } from './places-panel';

const PAGE_SIZE = 10;

@Component({
  selector: 'v-trips-page',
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
    Dialog,
    EmptyState,
    IconButton,
    Skeleton,
    MonthChart,
    PlacesPanel,
  ],
  templateUrl: './trips.page.html',
  styleUrl: './trips.page.scss',
})
export default class TripsPage {
  private readonly api = inject(Api);
  private readonly toast = inject(ToastService);
  private readonly i18n = inject(TranslocoService);
  private readonly confirm = viewChild.required<Dialog>('confirm');

  protected readonly icons = {
    empty: LucideHistory,
    gpx: LucideDownload,
    share: LucideLink,
    del: LucideTrash2,
    offline: LucideWifiOff,
  };
  protected readonly trips = signal<TripSummary[] | null>(null);
  protected readonly total = signal(0);
  protected readonly stats = signal<TripStats | null>(null);
  protected readonly failed = signal(false);
  protected readonly loadingMore = signal(false);
  protected readonly toDelete = signal<TripSummary | null>(null);
  protected readonly deleting = signal(false);
  protected readonly hasMore = computed(() => (this.trips()?.length ?? 0) < this.total());

  constructor() {
    this.load();
  }

  protected load(): void {
    this.failed.set(false);
    this.trips.set(null);
    this.api.trips(0, PAGE_SIZE).subscribe({
      next: (p) => {
        this.trips.set(p.items);
        this.total.set(p.total);
      },
      error: () => this.failed.set(true),
    });
    this.api.tripStats().subscribe({ next: (s) => this.stats.set(s), error: () => undefined });
  }

  protected more(): void {
    const loaded = this.trips()?.length ?? 0;
    this.loadingMore.set(true);
    this.api.trips(Math.floor(loaded / PAGE_SIZE), PAGE_SIZE).subscribe({
      next: (p) => {
        this.trips.update((list) => [
          ...(list ?? []),
          ...p.items.filter((t) => !list?.some((x) => x.id === t.id)),
        ]);
        this.loadingMore.set(false);
      },
      error: () => this.loadingMore.set(false),
    });
  }

  protected gpx(t: TripSummary): void {
    this.api.tripGpx(t.id).subscribe({
      next: (blob) => downloadBlob(blob, slug(t.title) + '.gpx'),
      error: (e) => this.toast.error(errorText(toApiError(e), this.i18n)),
    });
  }

  /** Creates the link if needed and copies it. */
  protected share(t: TripSummary): void {
    this.api.shareTrip(t.id).subscribe({
      next: async ({ url }) => {
        this.trips.update(
          (list) => list?.map((x) => (x.id === t.id ? { ...x, shared: true } : x)) ?? null,
        );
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

  protected askDelete(t: TripSummary): void {
    this.toDelete.set(t);
    this.confirm().open();
  }

  protected doDelete(): void {
    const t = this.toDelete();
    if (!t) return;
    this.deleting.set(true);
    this.api.deleteTrip(t.id).subscribe({
      next: () => {
        this.deleting.set(false);
        this.confirm().close();
        this.trips.update((list) => list?.filter((x) => x.id !== t.id) ?? null);
        this.total.update((n) => n - 1);
        this.api.tripStats().subscribe({ next: (s) => this.stats.set(s) });
        this.toast.show(this.i18n.translate('trips.deleted', { title: t.title }));
      },
      error: (e) => {
        this.deleting.set(false);
        this.toast.error(errorText(toApiError(e), this.i18n));
      },
    });
  }
}
