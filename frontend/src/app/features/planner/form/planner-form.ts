import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideArrowUpDown,
  LucideDynamicIcon,
  LucidePlus,
  LucideRoute,
  LucideSlidersHorizontal,
  LucideX,
} from '@lucide/angular';
import { Connector } from '../../../core/api/models';
import { DistancePipe } from '../../../core/format/format';
import {
  Button,
  Chip,
  Field,
  IconButton,
  Input,
  Segmented,
  SegmentOption,
  Slider,
  Toggle,
} from '../../../shared/ui';
import { PlannerStore } from '../planner.store';
import { PlaceInput } from './place-input';

@Component({
  selector: 'v-planner-form',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    FormsModule,
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    DistancePipe,
    PlaceInput,
    Button,
    IconButton,
    Chip,
    Field,
    Input,
    Segmented,
    Slider,
    Toggle,
  ],
  templateUrl: './planner-form.html',
  styleUrl: './planner-form.scss',
})
export class PlannerForm {
  protected readonly store = inject(PlannerStore);

  protected readonly icons = {
    swap: LucideArrowUpDown,
    add: LucidePlus,
    remove: LucideX,
    plan: LucideRoute,
    options: LucideSlidersHorizontal,
  };

  /** Connectors the selected car can use; the filter only offers those. */
  protected readonly connectorOptions = computed<Connector[]>(
    () => this.store.vehicle()?.connectors ?? [],
  );

  protected readonly powerOptions: SegmentOption<number>[] = [
    { value: 0, label: inject(TranslocoService).translate('planner.form.anyPower') },
    { value: 50, label: '50 kW+' },
    { value: 150, label: '150 kW+' },
  ];

  /** Range on the current charge down to the reserve, at rated consumption. */
  protected readonly rangeKm = computed(() => {
    const v = this.store.vehicle();
    if (!v) return null;
    const usablePct = Math.max(0, this.store.startSoc() - this.store.reserve());
    return (v.usableBatteryKwh * usablePct) / 100 / (v.consumptionKwh100km / 100);
  });

  protected readonly optionsChanged = computed(() => {
    let n = 0;
    if (this.store.connectors().length) n++;
    if (this.store.minPowerKw() > 0) n++;
    if (this.store.avoidHighways()) n++;
    return n;
  });
}
