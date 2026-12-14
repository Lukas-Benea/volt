import { ChangeDetectionStrategy, Component } from '@angular/core';

interface Swatch {
  token: string;
  name: string;
  role: string;
  ink?: string;
}

@Component({
  selector: 'v-sg-foundations',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './foundations.section.html',
  styleUrls: ['./_section.scss', './foundations.section.scss'],
})
export class FoundationsSection {
  protected readonly brand: Swatch[] = [
    {
      token: '--color-accent',
      name: 'Emerald',
      role: 'Primary actions, route, SoC',
      ink: '--color-on-accent',
    },
    {
      token: '--color-surface-inverse',
      name: 'Forest',
      role: 'Ink, inverse surfaces',
      ink: '--color-ink-inverse',
    },
    { token: '--color-canvas', name: 'Mint white', role: 'Page background', ink: '--color-ink' },
    { token: '--color-surface', name: 'Plate', role: 'Cards, panels, inputs', ink: '--color-ink' },
    {
      token: '--color-info',
      name: 'Motorway blue',
      role: 'Focus, information',
      ink: '--color-surface',
    },
  ];

  protected readonly status: Swatch[] = [
    {
      token: '--color-success',
      name: 'Success',
      role: 'Reached, saved',
      ink: '--color-surface',
    },
    {
      token: '--color-danger',
      name: 'Signal red',
      role: 'Below reserve, errors',
      ink: '--color-surface',
    },
    {
      token: '--color-accent-text',
      name: 'Emerald text',
      role: 'Links and accent text',
      ink: '--color-surface',
    },
  ];

  protected readonly inks = [
    { token: '--color-ink', label: 'Ink: headings and body' },
    { token: '--color-ink-muted', label: 'Muted: secondary text' },
    { token: '--color-ink-subtle', label: 'Subtle: hints and units' },
  ];

  protected readonly scale = [
    { token: '--text-4xl', px: 49, sample: '412', figures: true, note: 'Hero figure' },
    {
      token: '--text-3xl',
      px: 39,
      sample: 'Linz to Venice',
      figures: false,
      note: 'Page title, desktop',
    },
    {
      token: '--text-2xl',
      px: 31,
      sample: 'Your garage',
      figures: false,
      note: 'Page title, mobile',
    },
    { token: '--text-xl', px: 25, sample: 'Charging stops', figures: false, note: 'Section title' },
    {
      token: '--text-lg',
      px: 20,
      sample: 'Motorway services, Brenner',
      figures: false,
      note: 'Card title',
    },
    {
      token: '--text-md',
      px: 16,
      sample: 'Arrive with 24 %, charge for 22 minutes.',
      figures: false,
      note: 'Body',
    },
    {
      token: '--text-sm',
      px: 14,
      sample: 'Last updated 12 minutes ago',
      figures: false,
      note: 'Secondary',
    },
    { token: '--text-xs', px: 12, sample: 'kWh/100 km', figures: false, note: 'Units' },
  ];

  protected readonly spaces = [1, 2, 3, 4, 6, 8, 12, 16, 24];
  protected readonly radii = [
    { token: '--radius-xs', use: 'Badges' },
    { token: '--radius-sm', use: 'Controls' },
    { token: '--radius-md', use: 'Cards' },
    { token: '--radius-lg', use: 'Sheet, dialogs' },
  ];
  protected readonly shadows = [
    { token: '--shadow-1', use: 'Resting cards' },
    { token: '--shadow-2', use: 'Menus, popovers' },
    { token: '--shadow-3', use: 'Sheet, toasts' },
  ];
}
