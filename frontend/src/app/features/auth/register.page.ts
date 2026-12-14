import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { toApiError } from '../../core/api/api-error';
import { AuthStore } from '../../core/auth/auth.store';
import { applyServerErrors, errorText, fieldError } from '../../core/forms/form-errors';
import { Button, Field, Input } from '../../shared/ui';
import { AuthLayout } from './auth-layout';
import { safeReturn } from './login.page';

@Component({
  selector: 'v-register-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, TranslocoPipe, AuthLayout, Button, Field, Input],
  template: `
    <v-auth-layout
      [heading]="'auth.register.title' | transloco"
      [lead]="'auth.register.lead' | transloco"
    >
      <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        @if (formError()) {
          <p class="form-error" role="alert">{{ formError() }}</p>
        }
        <v-field [label]="'auth.name' | transloco" [error]="err('displayName')">
          <input vInput type="text" formControlName="displayName" autocomplete="name" />
        </v-field>
        <v-field [label]="'auth.email' | transloco" [error]="err('email')">
          <input
            vInput
            type="email"
            formControlName="email"
            autocomplete="email"
            inputmode="email"
          />
        </v-field>
        <v-field
          [label]="'auth.password' | transloco"
          [hint]="'auth.passwordHint' | transloco"
          [error]="err('password')"
        >
          <input vInput type="password" formControlName="password" autocomplete="new-password" />
        </v-field>
        <button v-button size="lg" block type="submit" [loading]="submitting()">
          {{ 'auth.register.submit' | transloco }}
        </button>
      </form>
      <p class="switch">
        {{ 'auth.register.haveAccount' | transloco }}
        <a routerLink="/login" [queryParams]="returnUrl() ? { returnUrl: returnUrl() } : null">{{
          'auth.register.toLogin' | transloco
        }}</a>
      </p>
    </v-auth-layout>
  `,
  styleUrl: './auth-form.scss',
})
export default class RegisterPage {
  readonly returnUrl = input<string>();

  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly i18n = inject(TranslocoService);

  protected readonly submitting = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    displayName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(60)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  protected err(name: 'displayName' | 'email' | 'password'): string | null {
    return fieldError(this.form.controls[name], this.i18n);
  }

  protected submit(): void {
    this.formError.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid || this.submitting()) return;
    this.submitting.set(true);
    const { displayName, email, password } = this.form.getRawValue();
    this.auth.register(displayName.trim(), email.trim(), password).subscribe({
      // New accounts start in the garage: planning needs a car.
      next: () =>
        void this.router.navigateByUrl(
          this.returnUrl() ? safeReturn(this.returnUrl()) : '/garage?welcome=1',
        ),
      error: (e) => {
        this.submitting.set(false);
        const error = toApiError(e);
        if (!applyServerErrors(this.form, error, this.i18n)) {
          this.formError.set(errorText(error, this.i18n));
        }
      },
    });
  }
}
