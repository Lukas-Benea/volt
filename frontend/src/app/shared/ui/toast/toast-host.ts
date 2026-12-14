import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import {
  LucideCircleAlert,
  LucideCircleCheck,
  LucideDynamicIcon,
  LucideIcon,
  LucideInfo,
  LucideX,
} from '@lucide/angular';
import { TranslocoPipe } from '@jsverse/transloco';
import { ToastService, ToastTone } from '../../../core/toast/toast.service';

const ICONS: Record<ToastTone, LucideIcon | null> = {
  neutral: null,
  info: LucideInfo,
  success: LucideCircleCheck,
  danger: LucideCircleAlert,
};

/** Renders the toast stack. Placed once in the app root. */
@Component({
  selector: 'v-toast-host',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideDynamicIcon, TranslocoPipe],
  template: `
    <div class="region" aria-live="polite" aria-relevant="additions">
      @for (toast of toasts(); track toast.id) {
        <div
          class="toast"
          [class]="'toast toast--' + toast.tone"
          [attr.role]="toast.tone === 'danger' ? 'alert' : 'status'"
        >
          @if (icon(toast.tone); as ic) {
            <svg [lucideIcon]="ic" class="icon" aria-hidden="true"></svg>
          }
          <p class="message">{{ toast.message }}</p>
          @if (toast.action; as action) {
            <button type="button" class="action" (click)="action.run(); dismiss(toast.id)">
              {{ action.label }}
            </button>
          }
          <button
            type="button"
            class="close"
            [attr.aria-label]="'common.dismiss' | transloco"
            (click)="dismiss(toast.id)"
          >
            <svg [lucideIcon]="closeIcon" aria-hidden="true"></svg>
          </button>
        </div>
      }
    </div>
  `,
  styleUrl: './toast-host.scss',
})
export class ToastHost {
  private readonly service = inject(ToastService);
  protected readonly toasts = this.service.toasts;
  protected readonly closeIcon = LucideX;

  protected icon(tone: ToastTone) {
    return ICONS[tone];
  }

  protected dismiss(id: number): void {
    this.service.dismiss(id);
  }
}
