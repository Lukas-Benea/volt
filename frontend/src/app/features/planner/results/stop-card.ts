import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideCoffee,
  LucideDynamicIcon,
  LucideIcon,
  LucideLandmark,
  LucideMapPin,
  LucideShoppingBag,
  LucideTrees,
  LucideZap,
} from '@lucide/angular';
import { Api } from '../../../core/api/api';
import { PlanStop, Poi } from '../../../core/api/models';
import { DistancePipe, DurationPipe, MoneyPipe } from '../../../core/format/format';
import { Badge, Button, Skeleton, SocMeter } from '../../../shared/ui';

const POI_ICONS: Record<Poi['category'], LucideIcon> = {
  food: LucideCoffee,
  culture: LucideLandmark,
  nature: LucideTrees,
  shop: LucideShoppingBag,
  sight: LucideLandmark,
  place: LucideMapPin,
};

/** One charging stop: where, how fast, from what to what, how long, how much, what is nearby. */
@Component({
  selector: 'v-stop-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    TranslocoPipe,
    LucideDynamicIcon,
    DurationPipe,
    MoneyPipe,
    Badge,
    Button,
    Skeleton,
    SocMeter,
  ],
  templateUrl: './stop-card.html',
  styleUrl: './stop-card.scss',
  host: { '[class.is-selected]': 'selected()' },
})
export class StopCard {
  readonly stop = input.required<PlanStop>();
  readonly reserve = input(15);
  readonly currency = input('EUR');
  readonly selected = input(false);
  readonly pick = output<void>();
  readonly poisChange = output<Poi[]>();

  private readonly api = inject(Api);
  protected readonly zap = LucideZap;
  protected readonly pois = signal<Poi[] | null>(null);
  protected readonly poisOpen = signal(false);
  protected readonly poisFailed = signal(false);

  private readonly distance = new DistancePipe();
  private readonly i18n = inject(TranslocoService);

  /** "After 164 km, Ionity, 0.4 km off the route" */
  protected readonly meta = computed(() => {
    const s = this.stop();
    const parts = [
      this.i18n.translate('planner.stop.atKm', { km: this.distance.transform(s.routeKm) }),
    ];
    if (s.operator) parts.push(s.operator);
    if (s.detourKm >= 0.3) {
      parts.push(
        this.i18n.translate('planner.stop.detour', {
          km: this.distance.transform(s.detourKm, 'full', 1),
        }),
      );
    }
    return parts.join(', ');
  });

  protected icon(p: Poi): LucideIcon {
    return POI_ICONS[p.category] ?? LucideMapPin;
  }

  protected togglePois(): void {
    const open = !this.poisOpen();
    this.poisOpen.set(open);
    this.pick.emit();
    if (!open) {
      this.poisChange.emit([]);
      return;
    }
    if (this.pois()) {
      this.poisChange.emit(this.pois() ?? []);
      return;
    }
    this.poisFailed.set(false);
    const s = this.stop();
    this.api.pois(s.lat, s.lon).subscribe({
      next: (list) => {
        this.pois.set(list);
        this.poisChange.emit(list);
      },
      error: () => {
        this.pois.set([]);
        this.poisFailed.set(true);
      },
    });
  }
}
