import {
  ChangeDetectionStrategy,
  Component,
  computed,
  forwardRef,
  input,
  signal,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

let nextId = 0;

/** Native range input with a label and the current value as a large figure. */
@Component({
  selector: 'v-slider',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="head">
      <label [attr.for]="id">{{ label() }}</label>
      <output class="figures value" [attr.for]="id">
        {{ value() }}<span class="unit">{{ unit() }}</span>
      </output>
    </div>
    <input
      type="range"
      [id]="id"
      [min]="min()"
      [max]="max()"
      [step]="step()"
      [value]="value()"
      [disabled]="disabled()"
      [attr.aria-valuetext]="value() + ' ' + unit()"
      [style.--fill]="fill()"
      (input)="onInput($event)"
      (blur)="onTouched()"
    />
  `,
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Slider), multi: true }],
  styleUrl: './slider.scss',
})
export class Slider implements ControlValueAccessor {
  readonly label = input.required<string>();
  readonly unit = input('');
  readonly min = input(0);
  readonly max = input(100);
  readonly step = input(1);

  protected readonly id = `v-slider-${nextId++}`;
  protected readonly value = signal(0);
  protected readonly disabled = signal(false);
  protected readonly fill = computed(
    () => `${((this.value() - this.min()) / (this.max() - this.min())) * 100}%`,
  );

  private onChange: (v: number) => void = () => undefined;
  protected onTouched: () => void = () => undefined;

  protected onInput(event: Event): void {
    const v = Number((event.target as HTMLInputElement).value);
    this.value.set(v);
    this.onChange(v);
  }

  writeValue(v: number | null): void {
    this.value.set(v ?? this.min());
  }
  registerOnChange(fn: (v: number) => void): void {
    this.onChange = fn;
  }
  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }
  setDisabledState(d: boolean): void {
    this.disabled.set(d);
  }
}
