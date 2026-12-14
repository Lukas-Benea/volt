import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  booleanAttribute,
  input,
  output,
  viewChild,
} from '@angular/core';
import { LucideDynamicIcon, LucideX } from '@lucide/angular';
import { TranslocoPipe } from '@jsverse/transloco';

let nextId = 0;

/**
 * Modal built on the native <dialog>: focus trap, Escape and inert background come from the
 * browser. On phones it slides up from the bottom; on larger screens it is centred.
 */
@Component({
  selector: 'v-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideDynamicIcon, TranslocoPipe],
  template: `
    <dialog
      #dialog
      [attr.aria-labelledby]="titleId"
      [class.wide]="wide()"
      tabindex="-1"
      (close)="closed.emit()"
      (click)="onBackdrop($event)"
      (keydown.escape)="close()"
    >
      <div class="panel">
        <header>
          <h2 [id]="titleId">{{ heading() }}</h2>
          <button
            type="button"
            class="close"
            [attr.aria-label]="'common.close' | transloco"
            (click)="close()"
          >
            <svg [lucideIcon]="closeIcon" aria-hidden="true"></svg>
          </button>
        </header>
        <div class="body"><ng-content /></div>
        <footer><ng-content select="[vDialogActions]" /></footer>
      </div>
    </dialog>
  `,
  styleUrl: './dialog.scss',
})
export class Dialog {
  readonly heading = input.required<string>();
  readonly wide = input(false, { transform: booleanAttribute });
  readonly closed = output<void>();

  protected readonly titleId = `v-dialog-${nextId++}`;
  protected readonly closeIcon = LucideX;
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  open(): void {
    const d = this.dialog().nativeElement;
    if (!d.open) d.showModal();
  }

  close(): void {
    this.dialog().nativeElement.close();
  }

  protected onBackdrop(event: MouseEvent): void {
    if (event.target === this.dialog().nativeElement) this.close();
  }
}
