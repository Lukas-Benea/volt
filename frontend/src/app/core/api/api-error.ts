import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './models';

/** Any HTTP failure as an {@link ApiError}; network problems get the code NETWORK. */
export function toApiError(error: unknown): ApiError {
  if (error instanceof HttpErrorResponse) {
    const body = error.error as Partial<ApiError> | null;
    if (body && typeof body === 'object' && typeof body.code === 'string') {
      return {
        status: error.status,
        code: body.code,
        message: body.message ?? '',
        fields: body.fields ?? [],
      };
    }
    if (error.status === 0) {
      return { status: 0, code: 'NETWORK', message: 'No connection to the server.' };
    }
    return { status: error.status, code: 'HTTP_' + error.status, message: error.message };
  }
  return { status: 0, code: 'UNKNOWN', message: String(error) };
}
