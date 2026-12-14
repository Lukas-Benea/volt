import { Injectable, inject, signal } from '@angular/core';
import { Api } from '../api/api';
import { Place, RecentSearch, SavedPlace } from '../api/models';

/** Saved places and recent searches, shared by every place input and the trips page. */
@Injectable({ providedIn: 'root' })
export class PlacesStore {
  private readonly api = inject(Api);

  readonly saved = signal<SavedPlace[] | null>(null);
  readonly recent = signal<RecentSearch[] | null>(null);

  load(force = false): void {
    if (force || this.saved() === null) {
      this.api
        .places()
        .subscribe({ next: (p) => this.saved.set(p), error: () => this.saved.set([]) });
    }
    if (force || this.recent() === null) {
      this.api
        .recentSearches()
        .subscribe({ next: (r) => this.recent.set(r), error: () => this.recent.set([]) });
    }
  }

  remember(place: Place): void {
    this.api.addRecentSearch(place).subscribe({
      next: (r) =>
        this.recent.update((list) =>
          [r, ...(list ?? []).filter((x) => x.label !== r.label)].slice(0, 10),
        ),
      error: () => undefined,
    });
  }

  clearRecent(): void {
    this.api.clearRecentSearches().subscribe({ next: () => this.recent.set([]) });
  }
}
