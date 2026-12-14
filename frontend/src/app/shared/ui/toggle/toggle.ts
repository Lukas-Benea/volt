import { ChangeDetectionStrategy, Component, forwardRef, input, signal } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

let nextId = 0;

/** On/off switch with its label. Works with reactive forms. */
@Component({
  selector: 'v-toggle',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="text">
      <span class="label" [id]="labelId">{{ label() }}</span>
      @if (description()) {
        <span class="description" [id]="descId">{{ description() }}</span>
      }
    </span>
    <button
      type="button"
      role="switch"
      class="switch"
      [attr.aria-checked]="value()"
      [attr.aria-labelledby]="labelId"
      [attr.aria-describedby]="description() ? descId : null"
      [disabled]="disabled()"
      (click)="toggle()"
    >
      <span class="thumb"></span>
    </button>
  `,
  host: { '(click)': 'onHostClick($event)' },
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Toggle), multi: true }],
  styleUrl: './toggle.scss',
})
export class Toggle implements ControlValueAccessor {
  readonly label = input.required<string>();
  readonly description = input<string>();

  protected readonly value = signal(false);
  protected readonly disabled = signal(false);
  protected readonly labelId = `v-toggle-${nextId++}`;
  protected readonly descId = `${this.labelId}-desc`;

  private onChange: (v: boolean) => void = () => undefined;
  private onTouched: () => void = () => undefined;

  protected toggle(): void {
    if (this.disabled()) return;
    this.value.update((v) => !v);
    this.onChange(this.value());
    this.onTouched();
  }

  /** Clicking the label text toggles too, like a native label. */
  protected onHostClick(event: MouseEvent): void {
    if (!(event.target as HTMLElement).closest('button')) this.toggle();
  }

  writeValue(v: boolean | null): void {
    this.value.set(!!v);
  }
  registerOnChange(fn: (v: boolean) => void): void {
    this.onChange = fn;
  }
  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }
  setDisabledState(d: boolean): void {
    this.disabled.set(d);
  }
}
