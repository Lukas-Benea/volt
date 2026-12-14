import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  ViewEncapsulation,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TranslocoPipe } from '@jsverse/transloco';
import { AuthStore } from '../../core/auth/auth.store';
import { formatNumber } from '../../core/format/format';
import { Button, Logo } from '../../shared/ui';
import { Drive, DriveState, elevationY, profilePath } from './drive';
import { SAMPLE_TRIP } from './sample-trip';

interface ScrollCraftApi {
  destroy(): void;
  layout(): void;
}
interface ScrollCraftGlobal {
  mount(root: Element, opts?: object): ScrollCraftApi;
}
declare global {
  interface Window {
    ScrollCraft?: ScrollCraftGlobal;
  }
}

const ENGINE_JS = '/landing/engine/scrollcraft.js';
const ENGINE_CSS = '/landing/engine/scrollcraft.css';
const MAX_ELEVATION = 1400;
const TZ = 'Europe/Vienna';

/**
 * Public landing page. One real Volt³ plan told leg by leg; scrolling through the third act
 * drives the car along the real elevation profile. The scroll-craft engine is loaded from
 * /landing/engine only while this page is mounted, so its global styles never reach the app.
 */
@Component({
  selector: 'v-landing-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  encapsulation: ViewEncapsulation.None,
  imports: [RouterLink, TranslocoPipe, Button, Logo],
  templateUrl: './landing.page.html',
  styleUrl: './landing.page.scss',
  host: { class: 'lp' },
})
export default class LandingPage {
  protected readonly auth = inject(AuthStore);
  private readonly doc = inject(DOCUMENT);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly driveAct = viewChild.required<ElementRef<HTMLElement>>('driveAct');
  private readonly arrivalAct = viewChild.required<ElementRef<HTMLElement>>('arrivalAct');

  protected readonly trip = SAMPLE_TRIP;
  private readonly drive = new Drive(SAMPLE_TRIP);
  protected readonly path = profilePath(SAMPLE_TRIP, MAX_ELEVATION);
  protected readonly stopX = SAMPLE_TRIP.stops.map((s) => (s.km / SAMPLE_TRIP.distanceKm) * 100);
  protected readonly ticks = [0, 100, 200, 300, 400, 500];
  protected readonly elevTicks = [0, 500, 1000];

  /** Raw progress through the drive act, 0 before it and 1 after it. */
  private readonly progress = signal(0);
  protected readonly state = computed<DriveState>(() => this.drive.at(this.progress()));
  protected readonly socRounded = computed(() => Math.round(this.state().soc));
  protected readonly lowBattery = computed(() => this.state().soc < this.trip.reserve + 3);
  protected readonly markerX = computed(() => (this.state().km / this.trip.distanceKm) * 1000);
  protected readonly markerY = computed(() => elevationY(this.state().elevation, MAX_ELEVATION));
  protected readonly clock = computed(() => this.clockAt(this.state().elapsed));
  protected readonly kmText = computed(() => formatNumber(this.state().km));
  protected readonly elevText = computed(() =>
    formatNumber(Math.round(this.state().elevation / 10) * 10),
  );
  protected readonly chargeMinutes = this.trip.stops.map((s) => Math.round(s.chargeSeconds / 60));
  protected readonly departure = this.clockAt(0);
  protected readonly arrival = this.clockAt(this.trip.totalSeconds);
  protected readonly totalChargeMin = Math.round(this.trip.chargeSeconds / 60);
  protected readonly totalH = Math.floor(Math.round(this.trip.totalSeconds / 60) / 60);
  protected readonly totalMin = Math.round(this.trip.totalSeconds / 60) % 60;
  protected readonly coldRangeKm = Math.round(460 / SAMPLE_TRIP.consumptionFactor);
  protected readonly extraPct = Math.round((SAMPLE_TRIP.consumptionFactor - 1) * 100);
  protected readonly cost = new Intl.NumberFormat('en-GB', {
    style: 'currency',
    currency: SAMPLE_TRIP.currency,
  }).format(SAMPLE_TRIP.costTotal);
  protected readonly climb = formatNumber(SAMPLE_TRIP.climbM);
  protected readonly distance = formatNumber(SAMPLE_TRIP.distanceKm);
  protected readonly departureDay = new Intl.DateTimeFormat('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    timeZone: TZ,
  }).format(new Date(SAMPLE_TRIP.departureAt));

  protected readonly computedDay = new Intl.DateTimeFormat('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(new Date(SAMPLE_TRIP.computedOn));

  /** 0..1 position of the car on the route strip for the whole page. */
  protected readonly stripPos = computed(() => this.state().km / this.trip.distanceKm);

  constructor() {
    const destroyRef = inject(DestroyRef);
    let api: ScrollCraftApi | null = null;
    let frame = 0;
    let disposed = false;
    const html = this.doc.documentElement;
    const link = this.doc.createElement('link');
    link.rel = 'stylesheet';
    link.href = ENGINE_CSS;

    const read = () => {
      frame = 0;
      const el = this.driveAct().nativeElement;
      const r = el.getBoundingClientRect();
      const travel = Math.max(1, r.height - innerHeight);
      this.progress.set(Math.min(1, Math.max(0, -r.top / travel)));
    };
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(read);
    };

    // The page is art-directed light; the user's theme comes back when they leave.
    const previousTheme = html.getAttribute('data-theme');

    afterNextRender(() => {
      html.setAttribute('data-theme', 'light');
      html.classList.add('lp-on');
      this.doc.head.appendChild(link);
      addEventListener('scroll', onScroll, { passive: true });
      addEventListener('resize', onScroll, { passive: true });
      read();
      loadEngine(this.doc).then((sc) => {
        if (disposed || !sc) return;
        api = sc.mount(this.host.nativeElement);
      });
    });

    destroyRef.onDestroy(() => {
      disposed = true;
      api?.destroy();
      removeEventListener('scroll', onScroll);
      removeEventListener('resize', onScroll);
      if (frame) cancelAnimationFrame(frame);
      link.remove();
      html.classList.remove('lp-on', 'sc-ready');
      if (previousTheme) html.setAttribute('data-theme', previousTheme);
      else html.removeAttribute('data-theme');
    });
  }

  /** Jump links on the route strip: start, each stop, destination. */
  protected jump(target: 'start' | 'end' | number): void {
    const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const behavior = reduce ? 'auto' : 'smooth';
    if (target === 'start') {
      scrollTo({ top: 0, behavior });
      return;
    }
    if (target === 'end') {
      const top = this.arrivalAct().nativeElement.getBoundingClientRect().top + scrollY;
      scrollTo({ top, behavior });
      return;
    }
    const el = this.driveAct().nativeElement;
    const start = el.getBoundingClientRect().top + scrollY;
    const travel = el.offsetHeight - innerHeight;
    scrollTo({ top: start + travel * this.drive.progressAtStop(target), behavior });
  }

  private clockAt(seconds: number): string {
    const t = new Date(new Date(this.trip.departureAt).getTime() + seconds * 1000);
    return new Intl.DateTimeFormat('en-GB', {
      hour: '2-digit',
      minute: '2-digit',
      timeZone: TZ,
    }).format(t);
  }
}

let enginePromise: Promise<ScrollCraftGlobal | null> | null = null;

/** Loads the unmodified engine once per tab. Same origin, so the strict CSP allows it. */
function loadEngine(doc: Document): Promise<ScrollCraftGlobal | null> {
  if (window.ScrollCraft) return Promise.resolve(window.ScrollCraft);
  enginePromise ??= new Promise((resolve) => {
    const s = doc.createElement('script');
    s.src = ENGINE_JS;
    s.onload = () => resolve(window.ScrollCraft ?? null);
    s.onerror = () => {
      enginePromise = null;
      resolve(null);
    };
    doc.head.appendChild(s);
  });
  return enginePromise;
}
