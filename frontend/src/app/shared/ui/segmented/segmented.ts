import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  forwardRef,
  input,
  signal,
  viewChildren,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

export interface SegmentOption<T> {
  value: T;
  label: string;
}

/**
 * Pick one of 2 to 4 short options. Radio group semantics: one tab stop,
 * arrow keys move the selection.
 */
@Component({
  selector: 'v-segmented',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @for (opt of options(); track opt.value; let i = $index) {
      <button
        #segment
        type="button"
        role="radio"
        class="segment"
        [attr.aria-checked]="opt.value === value()"
        [tabIndex]="opt.value === value() || (value() === null && i === 0) ? 0 : -1"
        [disabled]="disabled()"
        (click)="select(opt.value)"
        (keydown)="onKey($event, i)"
      >
        {{ opt.label }}
      </button>
    }
  `,
  host: {
    role: 'radiogroup',
    '[attr.aria-label]': 'label()',
    '[style.--segments]': 'options().length',
  },
  providers: [
    { provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Segmented), multi: true },
  ],
  styleUrl: './segmented.scss',
})
export class Segmented<T = string> implements ControlValueAccessor {
  readonly options = input.required<SegmentOption<T>[]>();
  readonly label = input.required<string>();

  protected readonly value = signal<T | null>(null);
  protected readonly disabled = signal(false);
  private readonly segments = viewChildren<ElementRef<HTMLButtonElement>>('segment');

  private onChange: (v: T) => void = () => undefined;
  private onTouched: () => void = () => undefined;

  protected select(v: T): void {
    if (v === this.value()) return;
    this.value.set(v);
    this.onChange(v);
    this.onTouched();
  }

  protected onKey(event: KeyboardEvent, index: number): void {
    const step = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[event.key];
    if (!step) return;
    event.preventDefault();
    const opts = this.options();
    const next = (index + step + opts.length) % opts.length;
    this.select(opts[next].value);
    this.segments()[next]?.nativeElement.focus();
  }

  writeValue(v: T): void {
    this.value.set(v);
  }
  registerOnChange(fn: (v: T) => void): void {
    this.onChange = fn;
  }
  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }
  setDisabledState(d: boolean): void {
    this.disabled.set(d);
  }
}
