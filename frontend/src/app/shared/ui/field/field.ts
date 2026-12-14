import {
  ChangeDetectionStrategy,
  Component,
  Directive,
  booleanAttribute,
  computed,
  inject,
  input,
} from '@angular/core';

let nextId = 0;

/**
 * Label, hint and error around one control. The control inside gets `vInput`,
 * which wires up id, aria-describedby and aria-invalid automatically.
 */
@Component({
  selector: 'v-field',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="label-row">
      <label class="label" [attr.for]="controlId">{{ label() }}</label>
      @if (optionalText()) {
        <span class="optional">{{ optionalText() }}</span>
      }
    </div>
    <div class="control" [class.has-prefix]="hasPrefix()">
      <ng-content select="[vPrefix]" />
      <ng-content />
    </div>
    @if (error()) {
      <p class="error" [id]="errorId" role="alert">
        <svg viewBox="0 0 16 16" aria-hidden="true">
          <path d="M8 1.5 15 14H1z M8 6v3.5 M8 11.5v.01" />
        </svg>
        {{ error() }}
      </p>
    } @else if (hint()) {
      <p class="hint" [id]="hintId">{{ hint() }}</p>
    }
  `,
  host: { class: 'v-field', '[class.is-invalid]': '!!error()' },
  styleUrl: './field.scss',
})
export class Field {
  readonly label = input.required<string>();
  readonly hint = input<string>();
  readonly error = input<string | null>();
  /** Text shown next to the label, for example "Optional". */
  readonly optionalText = input<string>();
  readonly hasPrefix = input(false, { transform: booleanAttribute });

  readonly controlId = `v-field-${nextId++}`;
  readonly hintId = `${this.controlId}-hint`;
  readonly errorId = `${this.controlId}-error`;

  readonly describedBy = computed(() =>
    this.error() ? this.errorId : this.hint() ? this.hintId : null,
  );
}

@Directive({
  selector: 'input[vInput], select[vInput], textarea[vInput]',
  host: {
    class: 'v-input',
    '[id]': 'field?.controlId ?? null',
    '[attr.aria-describedby]': 'field?.describedBy() ?? null',
    '[attr.aria-invalid]': 'field?.error() ? "true" : null',
  },
})
export class Input {
  protected readonly field = inject(Field, { optional: true });
}

/** Wraps an icon placed at the start of a field: `<span vPrefix><svg ...></svg></span>`. */
@Directive({ selector: '[vPrefix]', host: { class: 'v-prefix', 'aria-hidden': 'true' } })
export class Prefix {}
