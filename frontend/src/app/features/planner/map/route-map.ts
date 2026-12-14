import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  effect,
  inject,
  input,
  output,
} from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import * as L from 'leaflet';
import { Place, Poi } from '../../../core/api/models';
import { ThemeService } from '../../../core/theme/theme.service';
import { decodePolyline } from '../../../shared/geo/polyline';
import { endIcon, poiIcon, startIcon, stopIcon, viaIcon } from './map-icons';

export interface MapStop {
  position: number;
  lat: number;
  lon: number;
  name: string;
}

/**
 * Standard OpenStreetMap tiles: free, no key. A CSS filter (route-map.scss) mutes them in light
 * mode and inverts them in dark mode, so the green route stays the strongest colour on the map.
 */
const TILES = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTRIBUTION =
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors';

/**
 * Leaflet map showing a route, its charging stops and nearby places.
 * Pure display: everything comes in through inputs, clicks go out through outputs.
 */
@Component({
  selector: 'v-route-map',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: '',
  host: { role: 'region', '[attr.aria-label]': 'ariaLabel' },
  styleUrl: './route-map.scss',
})
export class RouteMap {
  readonly geometry = input<string | null>(null);
  readonly origin = input<Place | null>(null);
  readonly destination = input<Place | null>(null);
  readonly waypoints = input<Place[]>([]);
  readonly stops = input<MapStop[]>([]);
  readonly selectedStop = input<number | null>(null);
  readonly pois = input<Poi[]>([]);
  /** Space covered by overlays (bottom sheet), so fitted routes stay visible. */
  readonly bottomInset = input(0);
  readonly stopSelect = output<number>();

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly theme = inject(ThemeService);
  protected readonly ariaLabel = inject(TranslocoService).translate('planner.map.label');

  private map?: L.Map;
  private tiles?: L.TileLayer;
  private readonly routeLayer = L.layerGroup();
  private readonly markerLayer = L.layerGroup();
  private readonly poiLayer = L.layerGroup();

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const map = L.map(this.host.nativeElement, {
        zoomControl: false,
        attributionControl: true,
        worldCopyJump: true,
      }).setView([47.6, 13.3], 6);
      L.control.zoom({ position: 'topright' }).addTo(map);
      this.routeLayer.addTo(map);
      this.poiLayer.addTo(map);
      this.markerLayer.addTo(map);
      this.map = map;
      this.applyTiles(this.theme.isDark());
      this.drawRoute(true);
      this.drawMarkers();
      const ro = new ResizeObserver(() => map.invalidateSize());
      ro.observe(this.host.nativeElement);
      destroyRef.onDestroy(() => {
        ro.disconnect();
        map.remove();
      });
    });

    effect(() => this.applyTiles(this.theme.isDark()));
    effect(() => {
      this.geometry();
      this.drawRoute(true);
    });
    effect(() => {
      this.origin();
      this.destination();
      this.waypoints();
      this.stops();
      this.selectedStop();
      this.drawMarkers();
    });
    effect(() => this.drawPois(this.pois()));
    effect(() => {
      const index = this.selectedStop();
      const stop = index == null ? null : this.stops()[index];
      if (stop && this.map) {
        // Close enough to see the places around the stop.
        this.map.setView([stop.lat, stop.lon], Math.max(this.map.getZoom(), 14), {
          animate: !reducedMotion(),
        });
      }
    });
  }

  private applyTiles(dark: boolean): void {
    this.host.nativeElement.classList.toggle('is-dark', dark);
    if (!this.map || this.tiles) return;
    this.tiles = L.tileLayer(TILES, { attribution: ATTRIBUTION, maxZoom: 19 }).addTo(this.map);
  }

  private drawRoute(fit: boolean): void {
    const map = this.map;
    if (!map) return;
    this.routeLayer.clearLayers();
    const encoded = this.geometry();
    if (!encoded) {
      this.fitPlaces();
      return;
    }
    const latlngs = decodePolyline(encoded);
    L.polyline(latlngs, {
      weight: 9,
      opacity: 1,
      interactive: false,
      className: 'route-casing',
    }).addTo(this.routeLayer);
    L.polyline(latlngs, {
      weight: 5,
      opacity: 1,
      interactive: false,
      className: 'route-line',
    }).addTo(this.routeLayer);
    if (fit) {
      map.fitBounds(L.latLngBounds(latlngs), {
        paddingTopLeft: [32, 32],
        paddingBottomRight: [32, 32 + this.bottomInset()],
        animate: !reducedMotion(),
      });
    }
  }

  private fitPlaces(): void {
    const map = this.map;
    if (!map) return;
    const pts = [this.origin(), this.destination(), ...this.waypoints()].filter(
      (p): p is Place => !!p,
    );
    if (pts.length === 1) {
      map.setView([pts[0].lat, pts[0].lon], 11, { animate: !reducedMotion() });
    } else if (pts.length > 1) {
      map.fitBounds(L.latLngBounds(pts.map((p) => [p.lat, p.lon] as [number, number])), {
        paddingTopLeft: [48, 48],
        paddingBottomRight: [48, 48 + this.bottomInset()],
      });
    }
  }

  private drawMarkers(): void {
    if (!this.map) return;
    this.markerLayer.clearLayers();
    const origin = this.origin();
    const destination = this.destination();
    if (origin) {
      L.marker([origin.lat, origin.lon], {
        icon: startIcon(),
        title: origin.label,
        keyboard: false,
      }).addTo(this.markerLayer);
    }
    this.waypoints().forEach((w) =>
      L.marker([w.lat, w.lon], { icon: viaIcon(), title: w.label, keyboard: false }).addTo(
        this.markerLayer,
      ),
    );
    if (destination) {
      L.marker([destination.lat, destination.lon], {
        icon: endIcon(),
        title: destination.label,
        keyboard: false,
      }).addTo(this.markerLayer);
    }
    const selected = this.selectedStop();
    this.stops().forEach((s, i) => {
      L.marker([s.lat, s.lon], {
        icon: stopIcon(s.position, i === selected),
        title: s.name,
        alt: s.name,
        riseOnHover: true,
        zIndexOffset: i === selected ? 1000 : 500,
      })
        .on('click', () => this.stopSelect.emit(i))
        .addTo(this.markerLayer);
    });
    if (!this.geometry()) this.fitPlaces();
  }

  private drawPois(pois: Poi[]): void {
    this.poiLayer.clearLayers();
    pois.forEach((p) =>
      L.marker([p.lat, p.lon], { icon: poiIcon(), title: p.name, keyboard: false })
        .bindTooltip(p.name, { direction: 'top', offset: [0, -6] })
        .addTo(this.poiLayer),
    );
  }
}

function reducedMotion(): boolean {
  return matchMedia('(prefers-reduced-motion: reduce)').matches;
}
