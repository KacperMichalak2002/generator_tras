import type { SubprofileId, VehicleType } from "./route";

export type SavedRoute = {
  id: string;
  name: string;
  vehicle: VehicleType;
  subprofile: SubprofileId;
  distanceKm: number;
  createdAt: string;
};
