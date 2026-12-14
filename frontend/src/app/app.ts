import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ThemeService } from './core/theme/theme.service';
import { ToastHost } from './shared/ui';

@Component({
  selector: 'v-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, ToastHost],
  template: `<router-outlet /><v-toast-host />`,
})
export class App {
  // Instantiated here so the stored theme is applied on startup.
  protected readonly theme = inject(ThemeService);
}
