import { ChangeDetectionStrategy, Component, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { LucideDynamicIcon, LucideLogOut } from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { Settings, ThemeSetting, UnitSystem } from '../../core/api/models';
import { AuthStore } from '../../core/auth/auth.store';
import { applyServerErrors, errorText, fieldError } from '../../core/forms/form-errors';
import { ToastService } from '../../core/toast/toast.service';
import {
  Button,
  Dialog,
  Field,
  Input,
  Segmented,
  SegmentOption,
  Slider,
  Toggle,
} from '../../shared/ui';

@Component({
  selector: 'v-profile-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    Button,
    Dialog,
    Field,
    Input,
    Segmented,
    Slider,
    Toggle,
  ],
  templateUrl: './profile.page.html',
  styleUrl: './profile.page.scss',
})
export default class ProfilePage {
  protected readonly auth = inject(AuthStore);
  private readonly api = inject(Api);
  private readonly toast = inject(ToastService);
  private readonly i18n = inject(TranslocoService);
  private readonly fb = inject(FormBuilder);
  private readonly deleteDialog = viewChild.required<Dialog>('deleteDialog');

  protected readonly logoutIcon = LucideLogOut;
  protected readonly savingProfile = signal(false);
  protected readonly savingPassword = signal(false);
  protected readonly savingSettings = signal(false);
  protected readonly deleting = signal(false);

  protected readonly unitOptions: SegmentOption<UnitSystem>[] = [
    { value: 'KM', label: this.i18n.translate('profile.units.km') },
    { value: 'MI', label: this.i18n.translate('profile.units.mi') },
  ];
  protected readonly themeOptions: SegmentOption<ThemeSetting>[] = [
    { value: 'SYSTEM', label: this.i18n.translate('profile.theme.system') },
    { value: 'LIGHT', label: this.i18n.translate('profile.theme.light') },
    { value: 'DARK', label: this.i18n.translate('profile.theme.dark') },
  ];

  private readonly user = this.auth.user()!;

  protected readonly profile = this.fb.nonNullable.group({
    displayName: [
      this.user.displayName,
      [Validators.required, Validators.minLength(2), Validators.maxLength(60)],
    ],
    email: [this.user.email, [Validators.required, Validators.email]],
    currentPassword: [''],
  });

  protected readonly password = this.fb.nonNullable.group({
    currentPassword: ['', [Validators.required]],
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  protected readonly settings = this.fb.nonNullable.group({
    unitSystem: [this.user.settings.unitSystem],
    theme: [this.user.settings.theme],
    avoidHighways: [this.user.settings.avoidHighways],
    defaultReservePct: [this.user.settings.defaultReservePct],
    defaultChargeTargetPct: [this.user.settings.defaultChargeTargetPct],
    priceHomeKwh: [
      this.user.settings.priceHomeKwh,
      [Validators.required, Validators.min(0), Validators.max(5)],
    ],
    priceAcKwh: [
      this.user.settings.priceAcKwh,
      [Validators.required, Validators.min(0), Validators.max(5)],
    ],
    priceDcKwh: [
      this.user.settings.priceDcKwh,
      [Validators.required, Validators.min(0), Validators.max(5)],
    ],
  });

  protected readonly deleteForm = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
  });

  protected readonly emailChanged = () =>
    this.profile.controls.email.value.trim().toLowerCase() !== (this.auth.user()?.email ?? '');

  protected err(
    group: 'profile' | 'password' | 'settings' | 'deleteForm',
    name: string,
  ): string | null {
    return fieldError((this[group] as FormGroup).get(name), this.i18n);
  }

  protected saveProfile(): void {
    this.profile.markAllAsTouched();
    if (this.profile.invalid) return;
    const v = this.profile.getRawValue();
    if (this.emailChanged() && !v.currentPassword) {
      this.profile.controls.currentPassword.setErrors({
        server: this.i18n.translate('profile.passwordForEmail'),
      });
      this.profile.controls.currentPassword.markAsTouched();
      return;
    }
    this.savingProfile.set(true);
    this.api
      .updateMe({
        displayName: v.displayName.trim(),
        email: this.emailChanged() ? v.email.trim() : undefined,
        currentPassword: this.emailChanged() ? v.currentPassword : undefined,
      })
      .subscribe({
        next: (user) => {
          this.savingProfile.set(false);
          this.auth.setUser(user);
          this.profile.controls.currentPassword.reset('');
          this.toast.success(this.i18n.translate('profile.profileSaved'));
        },
        error: (e) => this.fail(e, this.profile, this.savingProfile),
      });
  }

  protected savePassword(): void {
    this.password.markAllAsTouched();
    if (this.password.invalid) return;
    this.savingPassword.set(true);
    this.api.changePassword(this.password.getRawValue()).subscribe({
      next: () => {
        this.savingPassword.set(false);
        this.password.reset();
        this.toast.success(this.i18n.translate('profile.passwordSaved'));
      },
      error: (e) => this.fail(e, this.password, this.savingPassword),
    });
  }

  protected saveSettings(): void {
    this.settings.markAllAsTouched();
    if (this.settings.invalid) return;
    const current = this.auth.settings()!;
    const v = this.settings.getRawValue();
    const body: Settings = {
      ...current,
      ...v,
      priceHomeKwh: Number(v.priceHomeKwh),
      priceAcKwh: Number(v.priceAcKwh),
      priceDcKwh: Number(v.priceDcKwh),
    };
    this.savingSettings.set(true);
    this.api.updateSettings(body).subscribe({
      next: (s) => {
        this.savingSettings.set(false);
        this.auth.setSettings(s);
        this.toast.success(this.i18n.translate('profile.settingsSaved'));
      },
      error: (e) => this.fail(e, this.settings, this.savingSettings),
    });
  }

  protected openDelete(): void {
    this.deleteForm.reset();
    this.deleteDialog().open();
  }

  protected confirmDelete(): void {
    this.deleteForm.markAllAsTouched();
    if (this.deleteForm.invalid) return;
    this.deleting.set(true);
    this.api.deleteAccount(this.deleteForm.getRawValue().currentPassword).subscribe({
      next: () => {
        this.deleting.set(false);
        this.deleteDialog().close();
        this.auth.logout();
        this.toast.show(this.i18n.translate('profile.deleted'));
      },
      error: (e) => this.fail(e, this.deleteForm, this.deleting),
    });
  }

  private fail(
    e: unknown,
    form: Parameters<typeof applyServerErrors>[0],
    busy: ReturnType<typeof signal<boolean>>,
  ): void {
    busy.set(false);
    const error = toApiError(e);
    if (!applyServerErrors(form, error, this.i18n)) this.toast.error(errorText(error, this.i18n));
  }
}
