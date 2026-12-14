// Types mirroring the backend DTOs (backend/src/main/java/at/volt3/**/..Dtos.java).

export type Connector = 'CCS2' | 'TYPE2' | 'CHADEMO' | 'CCS1' | 'TYPE1' | 'TESLA';
export type Strategy = 'FEWEST_STOPS' | 'EARLIEST_ARRIVAL';
export type PlanStatus = 'NO_CHARGING_NEEDED' | 'OK' | 'UNREACHABLE';
export type UnitSystem = 'KM' | 'MI';
export type ThemeSetting = 'SYSTEM' | 'LIGHT' | 'DARK';

export interface ApiFieldError {
  field: string;
  code: string;
  message: string;
}

export interface ApiError {
  status: number;
  code: string;
  message: string;
  fields?: ApiFieldError[];
}

export interface Settings {
  unitSystem: UnitSystem;
  avoidHighways: boolean;
  theme: ThemeSetting;
  defaultReservePct: number;
  defaultChargeTargetPct: number;
  priceHomeKwh: number;
  priceAcKwh: number;
  priceDcKwh: number;
  currency: string;
  locale: string;
}

export interface User {
  id: string;
  email: string;
  displayName: string;
  createdAt: string;
  settings: Settings;
}

export interface AuthResponse {
  token: string;
  expiresAt: string;
  user: User;
}

export interface Vehicle {
  id: string;
  modelId: number | null;
  nickname: string | null;
  make: string;
  model: string;
  label: string;
  usableBatteryKwh: number;
  consumptionKwh100km: number;
  maxDcKw: number;
  maxAcKw: number;
  connectors: Connector[];
  massKg: number;
  lastSocPct: number;
  ratedRangeKm: number;
  active: boolean;
}

export type VehicleInput = Omit<Vehicle, 'id' | 'label' | 'ratedRangeKm' | 'active'>;

export interface VehicleModel {
  id: number;
  make: string;
  model: string;
  variant: string;
  yearFrom: number;
  usableBatteryKwh: number;
  consumptionKwh100km: number;
  maxDcKw: number;
  maxAcKw: number;
  connectors: Connector[];
  massKg: number;
}

export interface Place {
  label: string;
  lat: number;
  lon: number;
}

export interface GeoSuggestion {
  label: string;
  name: string;
  context: string;
  kind: string;
  lat: number;
  lon: number;
}

export type SavedPlaceKind = 'HOME' | 'WORK' | 'CUSTOM';

export interface SavedPlace {
  id: string;
  kind: SavedPlaceKind;
  label: string;
  address: string;
  lat: number;
  lon: number;
}

export interface RecentSearch {
  id: string;
  label: string;
  lat: number;
  lon: number;
  searchedAt: string;
}

export interface PlanFilters {
  connectors: Connector[];
  minPowerKw: number;
}

export interface PlanRequest {
  origin: Place;
  destination: Place;
  waypoints: Place[];
  vehicleId?: string;
  startSocPct?: number;
  reservePct?: number;
  chargeTargetPct?: number;
  departureAt?: string;
  avoidHighways?: boolean;
  filters?: PlanFilters;
}

export interface ElevationSample {
  km: number;
  elevation: number;
}

export interface PlanStop {
  position: number;
  stationId: number;
  name: string;
  operator: string | null;
  address: string | null;
  lat: number;
  lon: number;
  connector: Connector;
  powerKw: number;
  routeKm: number;
  detourKm: number;
  arriveSocPct: number;
  departSocPct: number;
  chargeSeconds: number;
  energyAddedKwh: number;
  cost: number;
  usageCost: string | null;
}

export interface PlanSummary {
  distanceKm: number;
  driveSeconds: number;
  chargeSeconds: number;
  stopOverheadSeconds: number;
  totalSeconds: number;
  departureAt: string;
  arrivalAt: string;
  arrivalSocPct: number;
  energyKwh: number;
  costOnRoute: number;
  costTotal: number;
  costPer100Km: number;
  currency: string;
  co2SavedKg: number;
  co2PetrolKg: number;
  co2ElectricKg: number;
}

export interface StrategyPlan {
  strategy: Strategy;
  status: PlanStatus;
  recommended: boolean;
  startBelowReserve: boolean;
  stops: PlanStop[];
  summary?: PlanSummary;
  strandedAtKm?: number;
  lastReachable?: { stationId: number; name: string; routeKm: number };
}

export interface PlanResponse {
  route: {
    geometry: string;
    distanceM: number;
    durationS: number;
    climbM: number;
    descentM: number;
    elevationProfile: ElevationSample[];
  };
  weather: { temperatureC: number; consumptionFactor: number; source: 'open-meteo' | 'default' };
  vehicle: { id: string; label: string; usableBatteryKwh: number; ratedRangeKm: number };
  inputs: {
    origin: Place;
    destination: Place;
    waypoints: Place[];
    startSocPct: number;
    reservePct: number;
    chargeTargetPct: number;
    departureAt: string;
    avoidHighways: boolean;
    connectors: Connector[];
    minPowerKw: number;
  };
  plans: StrategyPlan[];
  warnings: { code: string; message: string }[];
  stationsConsidered: number;
  assumptions: {
    petrolLitresPer100Km: number;
    petrolKgCo2PerLitre: number;
    gridGCo2PerKwh: number;
    chargingEfficiency: number;
    stopOverheadMinutes: number;
    corridorKm: number;
  };
}

export interface Poi {
  id: string;
  name: string;
  category: 'food' | 'culture' | 'nature' | 'shop' | 'sight' | 'place';
  distanceM: number;
  lat: number;
  lon: number;
}

export interface TripStop {
  position: number;
  stationId: number | null;
  name: string;
  operator: string | null;
  lat: number;
  lon: number;
  connector: Connector;
  powerKw: number;
  routeKm: number;
  arriveSocPct: number;
  departSocPct: number;
  chargeSeconds: number;
  cost: number;
}

export interface Trip {
  id?: string;
  title: string;
  vehicleId?: string;
  vehicleLabel: string;
  origin: Place;
  destination: Place;
  waypoints: Place[];
  strategy: Strategy;
  startSocPct: number;
  reservePct: number;
  arrivalSocPct: number;
  distanceM: number;
  driveSeconds: number;
  chargeSeconds: number;
  energyKwh: number;
  cost: number;
  currency: string;
  co2SavedKg: number;
  temperatureC: number | null;
  geometry: string;
  elevationProfile: ElevationSample[];
  stops: TripStop[];
  shareUrl?: string;
  departureAt: string;
  createdAt: string;
}

export interface TripSummary {
  id: string;
  title: string;
  vehicleLabel: string;
  origin: Place;
  destination: Place;
  strategy: Strategy;
  distanceM: number;
  driveSeconds: number;
  chargeSeconds: number;
  stopCount: number;
  cost: number;
  currency: string;
  co2SavedKg: number;
  shared: boolean;
  departureAt: string;
  createdAt: string;
}

export interface TripPage {
  items: TripSummary[];
  page: number;
  size: number;
  total: number;
}

export interface TripStats {
  trips: number;
  distanceKm: number;
  co2SavedKg: number;
  energyKwh: number;
  chargingStops: number;
  months: { month: string; distanceKm: number; trips: number }[];
}

export type SupportCategory = 'PLANNING' | 'ACCOUNT' | 'BUG' | 'OTHER';

export interface Ticket {
  reference: string;
  category: SupportCategory;
  subject: string;
  status: 'OPEN' | 'CLOSED';
  createdAt: string;
}
