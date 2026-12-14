import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import {
  LucideClock,
  LucideCoffee,
  LucideDynamicIcon,
  LucideMountain,
  LucideThermometerSnowflake,
  LucideZap,
} from '@lucide/angular';
import { Badge, Button, Card, Sheet, SheetSnap, SocMeter } from '../../../shared/ui';

@Component({
  selector: 'v-sg-patterns',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideDynamicIcon, Badge, Button, Card, Sheet, SocMeter],
  templateUrl: './patterns.section.html',
  styleUrls: ['./_section.scss', './patterns.section.scss'],
})
export class PatternsSection {
  protected readonly icons = {
    zap: LucideZap,
    clock: LucideClock,
    coffee: LucideCoffee,
    mountain: LucideMountain,
    cold: LucideThermometerSnowflake,
  };

  protected readonly snap = signal<SheetSnap>('peek');
}
