import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { Api } from '../../core/api/api';
import { ApiError, Connector, Vehicle, VehicleInput, VehicleModel } from '../../core/api/models';
import { DistancePipe } from '../../core/format/format';
import { applyServerErrors, errorText, fieldError } from '../../core/forms/form-errors';
import { Chip, Field, Input } from '../../shared/ui';

const ALL_CONNECTORS: Connector[] = ['CCS2', 'TYPE2', 'CHADEMO', 'TESLA', 'CCS1', 'TYPE1'];

/** Create or edit a vehicle. Picking a model fills in its values; every value stays editable. */
@Component({
  selector: 'v-vehicle-form',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, TranslocoPipe, DistancePipe, Chip, Field, Input],
  templateUrl: './vehicle-form.html',
  styleUrl: './vehicle-form.scss',
})
export class VehicleForm {
  readonly vehicle = input<Vehicle | null>(null);
  readonly submitted = output<VehicleInput>();

  private readonly api = inject(Api);
  private readonly i18n = inject(TranslocoService);
  protected readonly models = signal<VehicleModel[]>([]);
  protected readonly connectorsAll = ALL_CONNECTORS;
  protected readonly formError = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).group({
    modelId: [null as number | null],
    nickname: ['', [Validators.maxLength(40)]],
    make: ['', [Validators.required, Validators.maxLength(40)]],
    model: ['', [Validators.required, Validators.maxLength(60)]],
    usableBatteryKwh: [
      null as number | null,
      [Validators.required, Validators.min(10), Validators.max(250)],
    ],
    consumptionKwh100km: [
      null as number | null,
      [Validators.required, Validators.min(8), Validators.max(50)],
    ],
    maxDcKw: [null as number | null, [Validators.required, Validators.min(0), Validators.max(500)]],
    maxAcKw: [11 as number | null, [Validators.required, Validators.min(2), Validators.max(43)]],
    massKg: [
      1800 as number | null,
      [Validators.required, Validators.min(600), Validators.max(4000)],
    ],
    connectors: [['CCS2', 'TYPE2'] as Connector[], [Validators.required]],
  });

  private readonly values = toSignal(this.form.valueChanges, { initialValue: this.form.value });

  protected readonly range = computed(() => {
    const v = this.values();
    const kwh = Number(v.usableBatteryKwh);
    const cons = Number(v.consumptionKwh100km);
    return kwh > 0 && cons > 0 ? (kwh / cons) * 100 : null;
  });

  constructor() {
    this.api.vehicleModels().subscribe({ next: (m) => this.models.set(m) });
    effect(() => {
      const v = this.vehicle();
      if (v) {
        this.form.reset({
          modelId: v.modelId,
          nickname: v.nickname ?? '',
          make: v.make,
          model: v.model,
          usableBatteryKwh: v.usableBatteryKwh,
          consumptionKwh100km: v.consumptionKwh100km,
          maxDcKw: v.maxDcKw,
          maxAcKw: v.maxAcKw,
          massKg: v.massKg,
          connectors: v.connectors,
        });
      }
    });
  }

  protected pickModel(event: Event): void {
    const id = Number((event.target as HTMLSelectElement).value);
    const m = this.models().find((x) => x.id === id);
    if (!m) {
      this.form.patchValue({ modelId: null });
      return;
    }
    this.form.patchValue({
      modelId: m.id,
      make: m.make,
      model: `${m.model} ${m.variant}`,
      usableBatteryKwh: m.usableBatteryKwh,
      consumptionKwh100km: m.consumptionKwh100km,
      maxDcKw: m.maxDcKw,
      maxAcKw: m.maxAcKw,
      massKg: m.massKg,
      connectors: m.connectors,
    });
  }

  protected hasConnector(c: Connector): boolean {
    return (this.values().connectors ?? []).includes(c);
  }

  protected toggleConnector(c: Connector, on: boolean): void {
    const current = this.form.controls.connectors.value ?? [];
    this.form.controls.connectors.setValue(
      on ? [...new Set([...current, c])] : current.filter((x) => x !== c),
    );
    this.form.controls.connectors.markAsTouched();
  }

  protected err(name: keyof typeof this.form.controls): string | null {
    if (name === 'connectors') {
      const c = this.form.controls.connectors;
      return c.touched && !c.value?.length
        ? this.i18n.translate('garage.form.connectorsRequired')
        : fieldError(c, this.i18n);
    }
    return fieldError(this.form.controls[name], this.i18n);
  }

  /** Called by the dialog's save button. */
  submit(): boolean {
    this.formError.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid) return false;
    const v = this.form.getRawValue();
    this.submitted.emit({
      modelId: v.modelId,
      nickname: v.nickname?.trim() || null,
      make: v.make!.trim(),
      model: v.model!.trim(),
      usableBatteryKwh: Number(v.usableBatteryKwh),
      consumptionKwh100km: Number(v.consumptionKwh100km),
      maxDcKw: Number(v.maxDcKw),
      maxAcKw: Number(v.maxAcKw),
      massKg: Number(v.massKg),
      connectors: v.connectors ?? [],
      lastSocPct: this.vehicle()?.lastSocPct ?? 80,
    });
    return true;
  }

  showServerError(error: ApiError): void {
    if (!applyServerErrors(this.form, error, this.i18n)) {
      this.formError.set(errorText(error, this.i18n));
    }
  }
}
