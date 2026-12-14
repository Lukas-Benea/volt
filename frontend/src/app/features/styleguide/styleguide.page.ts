import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ThemePreference, ThemeService } from '../../core/theme/theme.service';
import { Segmented, SegmentOption } from '../../shared/ui';
import { FoundationsSection } from './sections/foundations.section';
import { ControlsSection } from './sections/controls.section';
import { FeedbackSection } from './sections/feedback.section';
import { PatternsSection } from './sections/patterns.section';

/**
 * Living reference for the design system. Developer documentation, so its copy is
 * English-only and not part of the translation files.
 */
@Component({
  selector: 'v-styleguide-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    FormsModule,
    Segmented,
    FoundationsSection,
    ControlsSection,
    FeedbackSection,
    PatternsSection,
  ],
  templateUrl: './styleguide.page.html',
  styleUrl: './styleguide.page.scss',
})
export default class StyleguidePage {
  protected readonly theme = inject(ThemeService);

  protected readonly themeOptions: SegmentOption<ThemePreference>[] = [
    { value: 'system', label: 'System' },
    { value: 'light', label: 'Light' },
    { value: 'dark', label: 'Dark' },
  ];

  protected readonly toc = [
    { id: 'colour', label: 'Colour' },
    { id: 'type', label: 'Type' },
    { id: 'space', label: 'Space and depth' },
    { id: 'buttons', label: 'Buttons' },
    { id: 'forms', label: 'Form controls' },
    { id: 'feedback', label: 'Badges and toasts' },
    { id: 'states', label: 'Loading, empty, error' },
    { id: 'battery', label: 'Battery meter' },
    { id: 'cards', label: 'Cards' },
    { id: 'sheet', label: 'Bottom sheet' },
  ];
}
