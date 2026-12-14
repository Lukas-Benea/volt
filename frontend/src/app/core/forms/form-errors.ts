import { AbstractControl, FormGroup } from '@angular/forms';
import { TranslocoService } from '@jsverse/transloco';
import { ApiError } from '../api/models';

/**
 * The message for a control's first error, or null while it is untouched or valid.
 * Server errors are stored as `{ server: message }` by {@link applyServerErrors}.
 */
export function fieldError(control: AbstractControl | null, i18n: TranslocoService): string | null {
  if (!control || !control.errors || !(control.touched || control.dirty)) return null;
  const e = control.errors;
  if (e['server']) return e['server'] as string;
  if (e['required']) return i18n.translate('forms.required');
  if (e['email']) return i18n.translate('forms.email');
  if (e['minlength'])
    return i18n.translate('forms.minLength', { n: e['minlength'].requiredLength });
  if (e['maxlength'])
    return i18n.translate('forms.maxLength', { n: e['maxlength'].requiredLength });
  if (e['min']) return i18n.translate('forms.min', { n: e['min'].min });
  if (e['max']) return i18n.translate('forms.max', { n: e['max'].max });
  if (e['mismatch']) return i18n.translate('forms.mismatch');
  return i18n.translate('forms.invalid');
}

/**
 * Puts field errors from the API on the matching controls. Returns true if at least one
 * field matched, so the caller knows whether a general message is still needed.
 */
export function applyServerErrors(
  form: FormGroup,
  error: ApiError,
  i18n: TranslocoService,
): boolean {
  let matched = false;
  for (const f of error.fields ?? []) {
    const control = form.get(f.field);
    if (control) {
      control.setErrors({
        ...(control.errors ?? {}),
        server: translateCode(f.code, f.message, i18n),
      });
      control.markAsTouched();
      matched = true;
    }
  }
  return matched;
}

/** Translated text for an API error code, falling back to the server's English message. */
export function translateCode(code: string, fallback: string, i18n: TranslocoService): string {
  const key = `errors.${code}`;
  const text = i18n.translate(key);
  return text === key ? fallback || i18n.translate('errors.UNKNOWN') : text;
}

export function errorText(error: ApiError, i18n: TranslocoService): string {
  return translateCode(error.code, error.message, i18n);
}
