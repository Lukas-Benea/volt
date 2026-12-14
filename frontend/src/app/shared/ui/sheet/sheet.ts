import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  model,
  signal,
} from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';

export type SheetSnap = 'peek' | 'half' | 'full';

const ORDER: SheetSnap[] = ['peek', 'half', 'full'];
/** Pointer velocity (px/ms) above which a release jumps one snap point in that direction. */
const FLING_VELOCITY = 0.5;

/**
 * Bottom sheet for the mobile planner. It fills its positioned parent and snaps to
 * three heights. Drag the handle, or use it as a button: Enter cycles, arrow keys step.
 */
@Component({
  selector: 'v-sheet',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslocoPipe],
  template: `
    <button
      type="button"
      class="handle"
      [attr.aria-label]="'sheet.handle' | transloco"
      [attr.aria-describedby]="stateId"
      (pointerdown)="onPointerDown($event)"
      (click)="onHandleClick()"
      (keydown)="onKey($event)"
    >
      <span class="grip"></span>
    </button>
    <span class="visually-hidden" [id]="stateId" aria-live="polite">{{
      'sheet.state.' + snap() | transloco
    }}</span>
    <div class="header"><ng-content select="[vSheetHeader]" /></div>
    <div class="body" [attr.inert]="snap() === 'peek' ? '' : null"><ng-content /></div>
  `,
  host: {
    '[class.is-dragging]': 'dragOffset() !== null',
    '[style.transform]': '"translateY(" + translate() + "px)"',
    '[attr.data-snap]': 'snap()',
  },
  styleUrl: './sheet.scss',
})
export class Sheet {
  readonly snap = model<SheetSnap>('peek');
  /** Visible height in the collapsed state, in px. */
  readonly peekHeight = input(148);
  /** Space kept free above the sheet when fully open, in px. */
  readonly topGap = input(56);

  private static nextId = 0;
  protected readonly stateId = `v-sheet-state-${Sheet.nextId++}`;

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly height = signal(0);
  protected readonly dragOffset = signal<number | null>(null);
  private suppressClick = false;

  private readonly visible = computed(() => {
    const h = this.height();
    switch (this.snap()) {
      case 'peek':
        return Math.min(this.peekHeight(), h);
      case 'half':
        return Math.round(h * 0.5);
      case 'full':
        return h - this.topGap();
    }
  });

  protected readonly translate = computed(() => {
    const base = this.height() - this.visible();
    const offset = this.dragOffset() ?? 0;
    return Math.max(this.topGap(), Math.min(this.height() - 48, base + offset));
  });

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const parent = this.host.nativeElement.parentElement;
      if (!parent) return;
      const ro = new ResizeObserver(([entry]) => this.height.set(entry.contentRect.height));
      ro.observe(parent);
      destroyRef.onDestroy(() => ro.disconnect());
    });
  }

  protected onPointerDown(event: PointerEvent): void {
    if (event.button !== 0) return;
    const handle = event.currentTarget as HTMLElement;
    handle.setPointerCapture(event.pointerId);
    const startY = event.clientY;
    let lastY = startY;
    let lastT = event.timeStamp;
    let velocity = 0;

    const move = (e: PointerEvent) => {
      const dt = Math.max(1, e.timeStamp - lastT);
      velocity = (e.clientY - lastY) / dt;
      lastY = e.clientY;
      lastT = e.timeStamp;
      this.dragOffset.set(e.clientY - startY);
    };
    const end = () => {
      handle.removeEventListener('pointermove', move);
      handle.removeEventListener('pointerup', end);
      handle.removeEventListener('pointercancel', end);
      const moved = Math.abs(lastY - startY) > 6;
      this.suppressClick = moved;
      if (moved) this.settle(velocity);
      this.dragOffset.set(null);
    };
    handle.addEventListener('pointermove', move);
    handle.addEventListener('pointerup', end);
    handle.addEventListener('pointercancel', end);
  }

  protected onHandleClick(): void {
    if (this.suppressClick) {
      this.suppressClick = false;
      return;
    }
    const i = ORDER.indexOf(this.snap());
    this.snap.set(ORDER[(i + 1) % ORDER.length]);
  }

  protected onKey(event: KeyboardEvent): void {
    const i = ORDER.indexOf(this.snap());
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      this.snap.set(ORDER[Math.min(ORDER.length - 1, i + 1)]);
    } else if (event.key === 'ArrowDown') {
      event.preventDefault();
      this.snap.set(ORDER[Math.max(0, i - 1)]);
    } else if (event.key === 'Escape' && this.snap() !== 'peek') {
      this.snap.set('peek');
    }
  }

  /** Picks the snap point after a drag: a fast flick steps one point, otherwise the closest wins. */
  private settle(velocity: number): void {
    const i = ORDER.indexOf(this.snap());
    if (velocity < -FLING_VELOCITY) {
      this.snap.set(ORDER[Math.min(ORDER.length - 1, i + 1)]);
      return;
    }
    if (velocity > FLING_VELOCITY) {
      this.snap.set(ORDER[Math.max(0, i - 1)]);
      return;
    }
    const h = this.height();
    const current = this.translate();
    const positions: Record<SheetSnap, number> = {
      peek: h - Math.min(this.peekHeight(), h),
      half: h - Math.round(h * 0.5),
      full: this.topGap(),
    };
    const closest = ORDER.reduce((a, b) =>
      Math.abs(positions[b] - current) < Math.abs(positions[a] - current) ? b : a,
    );
    this.snap.set(closest);
  }
}
