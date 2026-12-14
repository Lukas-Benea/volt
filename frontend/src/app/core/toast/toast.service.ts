import { Injectable, signal } from '@angular/core';

export type ToastTone = 'neutral' | 'success' | 'danger' | 'info';

export interface ToastAction {
  label: string;
  run: () => void;
}

export interface Toast {
  id: number;
  tone: ToastTone;
  message: string;
  action?: ToastAction;
  duration: number;
}

export interface ToastOptions {
  tone?: ToastTone;
  action?: ToastAction;
  /** Milliseconds until the toast closes. 0 keeps it open until dismissed. */
  duration?: number;
}

const MAX_VISIBLE = 3;

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 1;
  private readonly timers = new Map<number, ReturnType<typeof setTimeout>>();
  private readonly _toasts = signal<Toast[]>([]);

  readonly toasts = this._toasts.asReadonly();

  show(message: string, options: ToastOptions = {}): number {
    const toast: Toast = {
      id: this.nextId++,
      message,
      tone: options.tone ?? 'neutral',
      action: options.action,
      duration: options.duration ?? (options.action ? 8000 : 5000),
    };
    this._toasts.update((list) => [...list, toast].slice(-MAX_VISIBLE));
    if (toast.duration > 0) {
      this.timers.set(
        toast.id,
        setTimeout(() => this.dismiss(toast.id), toast.duration),
      );
    }
    return toast.id;
  }

  success(message: string, options: Omit<ToastOptions, 'tone'> = {}): number {
    return this.show(message, { ...options, tone: 'success' });
  }

  error(message: string, options: Omit<ToastOptions, 'tone'> = {}): number {
    return this.show(message, { duration: 0, ...options, tone: 'danger' });
  }

  dismiss(id: number): void {
    const timer = this.timers.get(id);
    if (timer) {
      clearTimeout(timer);
      this.timers.delete(id);
    }
    this._toasts.update((list) => list.filter((t) => t.id !== id));
  }
}
