import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideBriefcase,
  LucideClock,
  LucideDynamicIcon,
  LucideHouse,
  LucidePlus,
  LucideStar,
  LucideTrash2,
} from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { Place, SavedPlace, SavedPlaceKind } from '../../core/api/models';
import { errorText } from '../../core/forms/form-errors';
import { PlacesStore } from '../../core/places/places.store';
import { ToastService } from '../../core/toast/toast.service';
import {
  Button,
  Dialog,
  Field,
  IconButton,
  Input,
  Segmented,
  SegmentOption,
  Skeleton,
} from '../../shared/ui';
import { PlaceInput } from '../planner/form/place-input';

/** Saved places (Home, Work, others) and recent searches. */
@Component({
  selector: 'v-places-panel',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    FormsModule,
    TranslocoPipe,
    LucideDynamicIcon,
    Button,
    Dialog,
    Field,
    IconButton,
    Input,
    Segmented,
    Skeleton,
    PlaceInput,
  ],
  templateUrl: './places-panel.html',
  styleUrl: './places-panel.scss',
})
export class PlacesPanel {
  protected readonly places = inject(PlacesStore);
  private readonly api = inject(Api);
  private readonly toast = inject(ToastService);
  private readonly i18n = inject(TranslocoService);
  private readonly dialog = viewChild.required<Dialog>('dialog');

  protected readonly icons = { add: LucidePlus, del: LucideTrash2, recent: LucideClock };
  protected readonly kindIcon = { HOME: LucideHouse, WORK: LucideBriefcase, CUSTOM: LucideStar };

  protected readonly kindOptions: SegmentOption<SavedPlaceKind>[] = (
    ['HOME', 'WORK', 'CUSTOM'] as const
  ).map((k) => ({
    value: k,
    label: this.i18n.translate('places.kind.' + k),
  }));

  protected readonly kind = signal<SavedPlaceKind>('HOME');
  protected readonly label = signal('');
  protected readonly place = signal<Place | null>(null);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly takenKinds = computed(
    () => new Set((this.places.saved() ?? []).map((p) => p.kind)),
  );

  constructor() {
    this.places.load(true);
  }

  protected openAdd(): void {
    const taken = this.takenKinds();
    this.kind.set(!taken.has('HOME') ? 'HOME' : !taken.has('WORK') ? 'WORK' : 'CUSTOM');
    this.label.set('');
    this.place.set(null);
    this.error.set(null);
    this.dialog().open();
  }

  protected save(): void {
    const p = this.place();
    const kind = this.kind();
    const label =
      kind === 'CUSTOM' ? this.label().trim() : this.i18n.translate('places.kind.' + kind);
    if (!p || !label) {
      this.error.set(this.i18n.translate(p ? 'places.needName' : 'places.needPlace'));
      return;
    }
    this.saving.set(true);
    this.api.createPlace({ kind, label, address: p.label, lat: p.lat, lon: p.lon }).subscribe({
      next: (created) => {
        this.saving.set(false);
        this.places.saved.update((list) => [...(list ?? []), created]);
        this.dialog().close();
        this.toast.success(this.i18n.translate('places.saved', { label }));
      },
      error: (e) => {
        this.saving.set(false);
        this.error.set(errorText(toApiError(e), this.i18n));
      },
    });
  }

  protected remove(p: SavedPlace): void {
    this.api.deletePlace(p.id).subscribe({
      next: () => {
        this.places.saved.update((list) => list?.filter((x) => x.id !== p.id) ?? null);
        this.toast.show(this.i18n.translate('places.removed', { label: p.label }));
      },
      error: (e) => this.toast.error(errorText(toApiError(e), this.i18n)),
    });
  }
}
