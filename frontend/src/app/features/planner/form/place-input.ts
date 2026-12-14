import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  computed,
  effect,
  inject,
  input,
  model,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideBriefcase,
  LucideClock,
  LucideDynamicIcon,
  LucideHouse,
  LucideIcon,
  LucideLocateFixed,
  LucideMapPin,
  LucideStar,
  LucideX,
} from '@lucide/angular';
import { Subject, catchError, debounceTime, distinctUntilChanged, of, switchMap, tap } from 'rxjs';
import { Api } from '../../../core/api/api';
import { Place } from '../../../core/api/models';
import { PlacesStore } from '../../../core/places/places.store';
import { Spinner } from '../../../shared/ui';

interface Option {
  id: string;
  label: string;
  context: string;
  icon: LucideIcon;
  place?: Place;
  action?: 'locate';
  remember: boolean;
}

let nextId = 0;

/**
 * Place search with autocomplete (ARIA combobox). Empty and focused, it offers the current
 * location, saved places and recent searches.
 */
@Component({
  selector: 'v-place-input',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslocoPipe, LucideDynamicIcon, Spinner],
  templateUrl: './place-input.html',
  styleUrl: './place-input.scss',
  host: { '(focusout)': 'onFocusOut($event)' },
})
export class PlaceInput {
  readonly label = input.required<string>();
  readonly placeholder = input('');
  readonly marker = input<'start' | 'end' | 'via'>('via');
  readonly value = model<Place | null>(null);

  private readonly api = inject(Api);
  private readonly places = inject(PlacesStore);
  private readonly i18n = inject(TranslocoService);
  private readonly inputEl = viewChild.required<ElementRef<HTMLInputElement>>('field');

  protected readonly id = `v-place-${nextId++}`;
  protected readonly text = signal('');
  protected readonly open = signal(false);
  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly locating = signal(false);
  protected readonly active = signal(-1);
  private readonly results = signal<Option[] | null>(null);
  private readonly queries = new Subject<string>();

  protected readonly icons = { clear: LucideX, pin: LucideMapPin };

  protected readonly options = computed<Option[]>(() => {
    if (this.searching()) return this.results() ?? [];
    const opts: Option[] = [
      {
        id: 'locate',
        label: this.i18n.translate('planner.place.myLocation'),
        context: '',
        icon: LucideLocateFixed,
        action: 'locate',
        remember: false,
      },
    ];
    for (const p of this.places.saved() ?? []) {
      opts.push({
        id: 's' + p.id,
        label: p.label,
        context: p.address,
        icon: p.kind === 'HOME' ? LucideHouse : p.kind === 'WORK' ? LucideBriefcase : LucideStar,
        place: { label: p.address, lat: p.lat, lon: p.lon },
        remember: false,
      });
    }
    for (const r of (this.places.recent() ?? []).slice(0, 5)) {
      opts.push({
        id: 'r' + r.id,
        label: r.label,
        context: '',
        icon: LucideClock,
        place: r,
        remember: true,
      });
    }
    return opts;
  });

  /** True while the text is a search, not the label of the chosen place. */
  private readonly searching = computed(() => {
    const q = this.text().trim();
    return q.length >= 3 && q !== this.value()?.label;
  });

  protected readonly showEmpty = computed(
    () => this.searching() && !this.loading() && !this.failed() && this.results()?.length === 0,
  );

  constructor() {
    effect(() => {
      const v = this.value();
      this.text.set(v?.label ?? '');
    });
    this.queries
      .pipe(
        debounceTime(250),
        distinctUntilChanged(),
        tap(() => {
          this.loading.set(true);
          this.failed.set(false);
        }),
        switchMap((q) =>
          this.api.autocomplete(q).pipe(
            catchError(() => {
              this.failed.set(true);
              return of([]);
            }),
          ),
        ),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe((list) => {
        this.loading.set(false);
        this.active.set(list.length ? 0 : -1);
        const seen = new Set<string>();
        const unique = list.filter((s) => {
          const key = `${s.name}|${s.context}`;
          return seen.has(key) ? false : (seen.add(key), true);
        });
        this.results.set(
          unique.map((s, i) => ({
            id: 'g' + i,
            label: s.name || s.label,
            context: s.context,
            icon: LucideMapPin,
            place: { label: s.label, lat: s.lat, lon: s.lon },
            remember: true,
          })),
        );
      });
  }

  protected onFocus(): void {
    this.places.load();
    this.open.set(true);
  }

  protected onInput(event: Event): void {
    const q = (event.target as HTMLInputElement).value;
    this.text.set(q);
    this.open.set(true);
    this.active.set(-1);
    if (q.trim().length >= 3) {
      this.queries.next(q.trim());
    } else {
      this.results.set(null);
      this.loading.set(false);
    }
  }

  protected onKey(event: KeyboardEvent): void {
    const opts = this.options();
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        this.open.set(true);
        this.active.set(Math.min(opts.length - 1, this.active() + 1));
        break;
      case 'ArrowUp':
        event.preventDefault();
        this.active.set(Math.max(0, this.active() - 1));
        break;
      case 'Enter':
        if (this.open() && this.active() >= 0 && opts[this.active()]) {
          event.preventDefault();
          this.choose(opts[this.active()]);
        }
        break;
      case 'Escape':
        if (this.open()) {
          event.preventDefault();
          this.open.set(false);
        }
        break;
    }
  }

  protected choose(option: Option): void {
    if (option.action === 'locate') {
      this.locate();
      return;
    }
    if (!option.place) return;
    this.value.set(option.place);
    this.text.set(option.place.label);
    this.open.set(false);
    if (option.remember) this.places.remember(option.place);
  }

  protected clear(): void {
    this.value.set(null);
    this.text.set('');
    this.results.set(null);
    this.inputEl().nativeElement.focus();
  }

  protected onFocusOut(event: FocusEvent): void {
    const next = event.relatedTarget as Node | null;
    if (!next || !(event.currentTarget as HTMLElement).contains(next)) {
      this.open.set(false);
      // Typed text without choosing a suggestion is not a place; restore the chosen one.
      this.text.set(this.value()?.label ?? '');
    }
  }

  protected optionId(index: number): string {
    return `${this.id}-opt-${index}`;
  }

  private locate(): void {
    if (!('geolocation' in navigator)) {
      this.failed.set(true);
      return;
    }
    this.locating.set(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude: lat, longitude: lon } = pos.coords;
        this.api.reverse(lat, lon).subscribe({
          next: (r) => {
            this.locating.set(false);
            const label = r[0]?.label ?? this.i18n.translate('planner.place.myLocation');
            this.value.set({ label, lat, lon });
            this.open.set(false);
          },
          error: () => {
            this.locating.set(false);
            this.value.set({ label: this.i18n.translate('planner.place.myLocation'), lat, lon });
            this.open.set(false);
          },
        });
      },
      () => {
        this.locating.set(false);
        this.failed.set(true);
      },
      { enableHighAccuracy: false, timeout: 10000 },
    );
  }
}
