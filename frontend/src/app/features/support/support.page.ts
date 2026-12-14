import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { LucideCircleCheck, LucideDynamicIcon } from '@lucide/angular';
import { Api } from '../../core/api/api';
import { toApiError } from '../../core/api/api-error';
import { SupportCategory, Ticket } from '../../core/api/models';
import { AuthStore } from '../../core/auth/auth.store';
import { applyServerErrors, errorText, fieldError } from '../../core/forms/form-errors';
import { Button, Field, Input, Logo } from '../../shared/ui';

@Component({
  selector: 'v-support-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    TranslocoPipe,
    LucideDynamicIcon,
    Button,
    Field,
    Input,
    Logo,
  ],
  templateUrl: './support.page.html',
  styleUrl: './support.page.scss',
})
export default class SupportPage {
  protected readonly auth = inject(AuthStore);
  private readonly api = inject(Api);
  private readonly i18n = inject(TranslocoService);

  protected readonly doneIcon = LucideCircleCheck;
  protected readonly categories: SupportCategory[] = ['PLANNING', 'ACCOUNT', 'BUG', 'OTHER'];
  protected readonly sending = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly ticket = signal<Ticket | null>(null);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    name: [
      this.auth.user()?.displayName ?? '',
      [Validators.required, Validators.minLength(2), Validators.maxLength(60)],
    ],
    email: [this.auth.user()?.email ?? '', [Validators.required, Validators.email]],
    category: ['PLANNING' as SupportCategory, [Validators.required]],
    subject: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120)]],
    message: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(4000)]],
  });

  protected err(name: keyof typeof this.form.controls): string | null {
    return fieldError(this.form.controls[name], this.i18n);
  }

  protected submit(): void {
    this.formError.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid || this.sending()) return;
    this.sending.set(true);
    this.api.createTicket(this.form.getRawValue()).subscribe({
      next: (t) => {
        this.sending.set(false);
        this.ticket.set(t);
      },
      error: (e) => {
        this.sending.set(false);
        const error = toApiError(e);
        if (!applyServerErrors(this.form, error, this.i18n))
          this.formError.set(errorText(error, this.i18n));
      },
    });
  }

  protected another(): void {
    this.ticket.set(null);
    this.form.patchValue({ subject: '', message: '' });
    this.form.markAsUntouched();
  }
}
