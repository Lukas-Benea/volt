import {
  ChangeDetectionStrategy,
  Component,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  LucideCar,
  LucideDynamicIcon,
  LucidePencil,
  LucidePlus,
  LucideTrash2,
  LucideWifiOff,
} from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { Vehicle, VehicleInput } from '../../core/api/models';
import { DistancePipe } from '../../core/format/format';
import { errorText } from '../../core/forms/form-errors';
import { ToastService } from '../../core/toast/toast.service';
import { Badge, Button, Dialog, EmptyState, IconButton, Skeleton } from '../../shared/ui';
import { VehicleForm } from './vehicle-form';

@Component({
  selector: 'v-garage-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    DistancePipe,
    Badge,
    Button,
    Dialog,
    EmptyState,
    IconButton,
    Skeleton,
    VehicleForm,
  ],
  templateUrl: './garage.page.html',
  styleUrl: './garage.page.scss',
})
export default class GaragePage {
  /** Set after registration: explains why the garage comes first. */
  readonly welcome = input<string>();

  private readonly api = inject(Api);
  private readonly toast = inject(ToastService);
  private readonly i18n = inject(TranslocoService);
  private readonly editor = viewChild.required<Dialog>('editor');
  private readonly confirm = viewChild.required<Dialog>('confirm');
  private readonly form = viewChild<VehicleForm>('form');

  protected readonly icons = {
    add: LucidePlus,
    edit: LucidePencil,
    del: LucideTrash2,
    car: LucideCar,
    offline: LucideWifiOff,
  };
  protected readonly vehicles = signal<Vehicle[] | null>(null);
  protected readonly failed = signal(false);
  protected readonly editing = signal<Vehicle | null>(null);
  protected readonly saving = signal(false);
  protected readonly toDelete = signal<Vehicle | null>(null);
  protected readonly busy = signal<string | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.failed.set(false);
    this.api
      .vehicles()
      .subscribe({ next: (v) => this.vehicles.set(v), error: () => this.failed.set(true) });
  }

  protected openNew(): void {
    this.editing.set(null);
    this.editor().open();
  }

  protected openEdit(v: Vehicle): void {
    this.editing.set(v);
    this.editor().open();
  }

  protected submitForm(): void {
    this.form()?.submit();
  }

  protected save(body: VehicleInput): void {
    const current = this.editing();
    this.saving.set(true);
    const req = current ? this.api.updateVehicle(current.id, body) : this.api.createVehicle(body);
    req.subscribe({
      next: () => {
        this.saving.set(false);
        this.editor().close();
        this.toast.success(this.i18n.translate(current ? 'garage.updated' : 'garage.added'));
        this.load();
      },
      error: (e) => {
        this.saving.set(false);
        this.form()?.showServerError(toApiError(e));
      },
    });
  }

  protected activate(v: Vehicle): void {
    this.busy.set(v.id);
    this.api.activateVehicle(v.id).subscribe({
      next: () => {
        this.busy.set(null);
        this.toast.show(this.i18n.translate('garage.activated', { label: v.label }));
        this.load();
      },
      error: (e) => {
        this.busy.set(null);
        this.toast.error(errorText(toApiError(e), this.i18n));
      },
    });
  }

  protected askDelete(v: Vehicle): void {
    this.toDelete.set(v);
    this.confirm().open();
  }

  protected doDelete(): void {
    const v = this.toDelete();
    if (!v) return;
    this.busy.set(v.id);
    this.api.deleteVehicle(v.id).subscribe({
      next: () => {
        this.busy.set(null);
        this.confirm().close();
        this.toast.show(this.i18n.translate('garage.deleted', { label: v.label }));
        this.load();
      },
      error: (e) => {
        this.busy.set(null);
        this.toast.error(errorText(toApiError(e), this.i18n));
      },
    });
  }
}
