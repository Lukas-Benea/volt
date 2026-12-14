import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AuthResponse,
  GeoSuggestion,
  PlanRequest,
  PlanResponse,
  Poi,
  RecentSearch,
  SavedPlace,
  Settings,
  Strategy,
  SupportCategory,
  Ticket,
  Trip,
  TripPage,
  TripStats,
  User,
  Vehicle,
  VehicleInput,
  VehicleModel,
} from './models';

const BASE = '/api/v1';

/** Typed client for the Volt³ API. One method per endpoint, no logic. */
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  // Auth and account
  register(body: {
    displayName: string;
    email: string;
    password: string;
  }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${BASE}/auth/register`, body);
  }
  login(body: { email: string; password: string }): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${BASE}/auth/login`, body);
  }
  me(): Observable<User> {
    return this.http.get<User>(`${BASE}/me`);
  }
  updateMe(body: {
    displayName?: string;
    email?: string;
    currentPassword?: string;
  }): Observable<User> {
    return this.http.patch<User>(`${BASE}/me`, body);
  }
  changePassword(body: { currentPassword: string; newPassword: string }): Observable<void> {
    return this.http.put<void>(`${BASE}/me/password`, body);
  }
  updateSettings(body: Settings): Observable<Settings> {
    return this.http.put<Settings>(`${BASE}/me/settings`, body);
  }
  deleteAccount(currentPassword: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/me`, { body: { currentPassword } });
  }

  // Garage
  vehicleModels(q?: string): Observable<VehicleModel[]> {
    const params = q ? new HttpParams().set('q', q) : undefined;
    return this.http.get<VehicleModel[]>(`${BASE}/vehicle-models`, { params });
  }
  vehicles(): Observable<Vehicle[]> {
    return this.http.get<Vehicle[]>(`${BASE}/vehicles`);
  }
  createVehicle(body: VehicleInput): Observable<Vehicle> {
    return this.http.post<Vehicle>(`${BASE}/vehicles`, body);
  }
  updateVehicle(id: string, body: VehicleInput): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${BASE}/vehicles/${id}`, body);
  }
  updateVehicleSoc(id: string, socPct: number): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${BASE}/vehicles/${id}/soc`, { socPct });
  }
  deleteVehicle(id: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/vehicles/${id}`);
  }
  activateVehicle(id: string): Observable<Vehicle> {
    return this.http.post<Vehicle>(`${BASE}/vehicles/${id}/activate`, {});
  }

  // Places
  autocomplete(q: string, near?: { lat: number; lon: number }): Observable<GeoSuggestion[]> {
    let params = new HttpParams().set('q', q);
    if (near) params = params.set('lat', near.lat).set('lon', near.lon);
    return this.http.get<GeoSuggestion[]>(`${BASE}/geo/autocomplete`, { params });
  }
  reverse(lat: number, lon: number): Observable<GeoSuggestion[]> {
    return this.http.get<GeoSuggestion[]>(`${BASE}/geo/reverse`, { params: { lat, lon } });
  }
  pois(lat: number, lon: number, radius = 1500): Observable<Poi[]> {
    return this.http.get<Poi[]>(`${BASE}/pois`, { params: { lat, lon, radius } });
  }
  places(): Observable<SavedPlace[]> {
    return this.http.get<SavedPlace[]>(`${BASE}/places`);
  }
  createPlace(body: Omit<SavedPlace, 'id'>): Observable<SavedPlace> {
    return this.http.post<SavedPlace>(`${BASE}/places`, body);
  }
  updatePlace(id: string, body: Omit<SavedPlace, 'id'>): Observable<SavedPlace> {
    return this.http.put<SavedPlace>(`${BASE}/places/${id}`, body);
  }
  deletePlace(id: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/places/${id}`);
  }
  recentSearches(): Observable<RecentSearch[]> {
    return this.http.get<RecentSearch[]>(`${BASE}/recent-searches`);
  }
  addRecentSearch(body: { label: string; lat: number; lon: number }): Observable<RecentSearch> {
    return this.http.post<RecentSearch>(`${BASE}/recent-searches`, body);
  }
  clearRecentSearches(): Observable<void> {
    return this.http.delete<void>(`${BASE}/recent-searches`);
  }

  // Planning and trips
  plan(body: PlanRequest): Observable<PlanResponse> {
    return this.http.post<PlanResponse>(`${BASE}/plans`, body);
  }
  saveTrip(body: { plan: PlanRequest; strategy: Strategy; title?: string }): Observable<Trip> {
    return this.http.post<Trip>(`${BASE}/trips`, body);
  }
  trips(page = 0, size = 20): Observable<TripPage> {
    return this.http.get<TripPage>(`${BASE}/trips`, { params: { page, size } });
  }
  tripStats(): Observable<TripStats> {
    return this.http.get<TripStats>(`${BASE}/trips/stats`);
  }
  trip(id: string): Observable<Trip> {
    return this.http.get<Trip>(`${BASE}/trips/${id}`);
  }
  renameTrip(id: string, title: string): Observable<Trip> {
    return this.http.patch<Trip>(`${BASE}/trips/${id}`, { title });
  }
  deleteTrip(id: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/trips/${id}`);
  }
  shareTrip(id: string): Observable<{ token: string; url: string }> {
    return this.http.post<{ token: string; url: string }>(`${BASE}/trips/${id}/share`, {});
  }
  unshareTrip(id: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/trips/${id}/share`);
  }
  tripGpx(id: string): Observable<Blob> {
    return this.http.get(`${BASE}/trips/${id}/export.gpx`, { responseType: 'blob' });
  }
  sharedTrip(token: string): Observable<Trip> {
    return this.http.get<Trip>(`${BASE}/shared/${token}`);
  }

  // Support
  createTicket(body: {
    name: string;
    email: string;
    category: SupportCategory;
    subject: string;
    message: string;
  }): Observable<Ticket> {
    return this.http.post<Ticket>(`${BASE}/support/tickets`, body);
  }
}
