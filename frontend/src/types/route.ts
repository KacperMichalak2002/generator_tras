import type { FeatureCollection, LineString } from "geojson";
export type VehicleType = "bike" | "motorcycle";

export type SubprofileId = string;

export type Subprofile = {
  id: SubprofileId;
  name: string;
  vehicle: VehicleType;
  minKm: number;
  maxKm: number;
  speedKmh: number;
};

export type RouteParams = {
  vehicle: VehicleType;
  subprofile: SubprofileId;
  distanceKm: number;
  curviness: number;
  avoidMainRoads: boolean;
};

export type RouteRun = [category: string, from: number, to: number];

export type RouteProperties = {
  variant?: number;
  seed?: number;
  variantSeed?: number;
  lengthKm?: number;
  deviationPct?: number;
  durationMin?: number;
  turns?: number;
  turnsPerKm?: number;
  surfaceShares?: Record<string, number>;
  roadShares?: Record<string, number>;
  surfaceRuns?: RouteRun[];
  roadRuns?: RouteRun[];
  stroke?: string;
  "stroke-width"?: number;
  "line-opacity"?: number;
};

export type RouteCollection = FeatureCollection<LineString, RouteProperties> & {
  warnings?: string[];
};
