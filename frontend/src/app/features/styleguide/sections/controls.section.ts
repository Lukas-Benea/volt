import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { inject } from '@angular/core';
import {
  LucideDynamicIcon,
  LucideMapPin,
  LucidePlus,
  LucideRoute,
  LucideSearch,
  LucideTrash2,
  LucideX,
  LucideLocateFixed,
} from '@lucide/angular';
import {
  Button,
  Field,
  IconButton,
  Input,
  Prefix,
  Segmented,
  SegmentOption,
  Slider,
  Toggle,
} from '../../../shared/ui';

@Component({
  selector: 'v-sg-controls',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    LucideDynamicIcon,
    Button,
    IconButton,
    Field,
    Input,
    Prefix,
    Segmented,
    Slider,
    Toggle,
  ],
  templateUrl: './controls.section.html',
  styleUrls: ['./_section.scss', './controls.section.scss'],
})
export class ControlsSection {
  protected readonly icons = {
    route: LucideRoute,
    plus: LucidePlus,
    trash: LucideTrash2,
    search: LucideSearch,
    pin: LucideMapPin,
    close: LucideX,
    locate: LucideLocateFixed,
  };

  protected readonly saving = signal(false);

  protected readonly unitOptions: SegmentOption<'km' | 'mi'>[] = [
    { value: 'km', label: 'Kilometres' },
    { value: 'mi', label: 'Miles' },
  ];

  protected readonly form = inject(FormBuilder).nonNullable.group({
    destination: ['', [Validators.required, Validators.minLength(3)]],
    email: ['lukas@', [Validators.required, Validators.email]],
    connector: ['ccs2'],
    note: [''],
    reserve: [15],
    avoidHighways: [false],
    units: ['km' as 'km' | 'mi'],
  });

  protected error(name: 'destination' | 'email'): string | null {
    const c = this.form.controls[name];
    if (!c.touched || c.valid) return null;
    if (c.hasError('required'))
      return name === 'email' ? 'Enter your email address.' : 'Enter a destination.';
    if (c.hasError('email')) return 'This email address is missing the part after the @.';
    if (c.hasError('minlength')) return 'Type at least 3 characters to search.';
    return null;
  }

  protected submit(): void {
    this.form.markAllAsTouched();
  }

  protected fakeSave(): void {
    this.saving.set(true);
    setTimeout(() => this.saving.set(false), 1600);
  }
}
