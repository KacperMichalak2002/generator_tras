import {
  faBicycle,
  faMotorcycle,
  type IconDefinition,
} from "@fortawesome/free-solid-svg-icons";
import type { VehicleType } from "../../../types/route";

export const VEHICLE_INFO: Record<
  VehicleType,
  { label: string; icon: IconDefinition }
> = {
  bike: { label: "Rower", icon: faBicycle },
  motorcycle: { label: "Motocykl", icon: faMotorcycle },
};

export const VEHICLES = Object.keys(VEHICLE_INFO) as VehicleType[];

export function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}
