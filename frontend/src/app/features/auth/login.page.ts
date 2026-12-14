import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { LucideDynamicIcon, LucideEye, LucideEyeOff } from '@lucide/angular';
import { toApiError } from '../../core/api/api-error';
import { AuthStore } from '../../core/auth/auth.store';
import { applyServerErrors, errorText, fieldError } from '../../core/forms/form-errors';
import { Button, Field, IconButton, Input } from '../../shared/ui';
import { AuthLayout } from './auth-layout';

@Component({
  selector: 'v-login-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    AuthLayout,
    Button,
    IconButton,
    Field,
    Input,
  ],
  template: `
    <v-auth-layout
      [heading]="'auth.login.title' | transloco"
      [lead]="'auth.login.lead' | transloco"
    >
      <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        @if (formError()) {
          <p class="form-error" role="alert">{{ formError() }}</p>
        }
        <v-field [label]="'auth.email' | transloco" [error]="err('email')">
          <input
            vInput
            type="email"
            formControlName="email"
            autocomplete="email"
            inputmode="email"
          />
        </v-field>
        <v-field [label]="'auth.password' | transloco" [error]="err('password')">
          <div class="password">
            <input
              vInput
              [type]="showPassword() ? 'text' : 'password'"
              formControlName="password"
              autocomplete="current-password"
            />
            <button
              v-icon-button
              type="button"
              class="reveal"
              [attr.aria-label]="
                (showPassword() ? 'auth.hidePassword' : 'auth.showPassword') | transloco
              "
              [attr.aria-pressed]="showPassword()"
              (click)="showPassword.set(!showPassword())"
            >
              <svg [lucideIcon]="showPassword() ? icons.hide : icons.show" aria-hidden="true"></svg>
            </button>
          </div>
        </v-field>
        <button v-button size="lg" block type="submit" [loading]="submitting()">
          {{ 'auth.login.submit' | transloco }}
        </button>
      </form>
      <p class="switch">
        {{ 'auth.login.noAccount' | transloco }}
        <a routerLink="/register" [queryParams]="returnUrl() ? { returnUrl: returnUrl() } : null">{{
          'auth.login.toRegister' | transloco
        }}</a>
      </p>
    </v-auth-layout>
  `,
  styleUrl: './auth-form.scss',
})
export default class LoginPage {
  readonly returnUrl = input<string>();

  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly i18n = inject(TranslocoService);

  protected readonly icons = { show: LucideEye, hide: LucideEyeOff };
  protected readonly showPassword = signal(false);
  protected readonly submitting = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  protected err(name: 'email' | 'password'): string | null {
    return fieldError(this.form.controls[name], this.i18n);
  }

  protected submit(): void {
    this.formError.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid || this.submitting()) return;
    this.submitting.set(true);
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => void this.router.navigateByUrl(safeReturn(this.returnUrl())),
      error: (e) => {
        this.submitting.set(false);
        const error = toApiError(e);
        if (error.code === 'INVALID_CREDENTIALS') {
          this.form.controls.password.setErrors({ server: errorText(error, this.i18n) });
        } else if (!applyServerErrors(this.form, error, this.i18n)) {
          this.formError.set(errorText(error, this.i18n));
        }
      },
    });
  }
}

/** Only internal paths, never another origin. */
export function safeReturn(url: string | undefined): string {
  return url && url.startsWith('/') && !url.startsWith('//') ? url : '/plan';
}
