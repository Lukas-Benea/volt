import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import {
  LucideCircleCheck,
  LucideDynamicIcon,
  LucidePlugZap,
  LucideRoute,
  LucideTriangleAlert,
  LucideWifiOff,
  LucideZap,
} from '@lucide/angular';
import { ToastService } from '../../../core/toast/toast.service';
import { Badge, Button, EmptyState, Skeleton, Spinner } from '../../../shared/ui';

@Component({
  selector: 'v-sg-feedback',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideDynamicIcon, Badge, Button, EmptyState, Skeleton, Spinner],
  templateUrl: './feedback.section.html',
  styleUrls: ['./_section.scss', './feedback.section.scss'],
})
export class FeedbackSection {
  private readonly toast = inject(ToastService);

  protected readonly icons = {
    zap: LucideZap,
    plug: LucidePlugZap,
    check: LucideCircleCheck,
    alert: LucideTriangleAlert,
    route: LucideRoute,
    offline: LucideWifiOff,
  };

  protected showSaved(): void {
    this.toast.success('Trip saved', {
      action: { label: 'View trips', run: () => undefined },
    });
  }

  protected showDeleted(): void {
    this.toast.show('Vehicle deleted', {
      action: { label: 'Undo', run: () => this.toast.show('Vehicle restored') },
    });
  }

  protected showError(): void {
    this.toast.error('Could not load charging stations. Check your connection and try again.');
  }

  protected showInfo(): void {
    this.toast.show('Prices updated for this trip', { tone: 'info' });
  }
}
