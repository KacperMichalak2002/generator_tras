import type { LineString } from "geojson";
import type { SubprofileId, VehicleType } from "./route";

export type SavedRouteSummary = {
  id: number;
  name: string;
  subprofile: SubprofileId;
  distanceKm: number;
  createdAt: string;
};

export type SavedRoute = SavedRouteSummary & {
  vehicle: VehicleType | undefined;
};

export type SavedRouteDetails = SavedRouteSummary & {
  startLat: number;
  startLon: number;
  seed: number | null;
  geometry: LineString;
};
