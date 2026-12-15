import { create } from "zustand";
import type {
  RouteCollection,
  RouteParams,
  SubprofileId,
} from "../types/route";

const DEFAULT_PARAMS: RouteParams = {
  vehicle: "bike",
  subprofile: "bike_road",
  distanceKm: 50,
  curviness: 50,
  avoidMainRoads: true,
};

export type RouteOrigin = {
  subprofile: SubprofileId;
  distanceKm: number;
  start: [number, number];
};

type RouteState = {
  params: RouteParams;
  start: [number, number] | null;
  routes: RouteCollection | null;
  origin: RouteOrigin | null;
  selectedVariant: number | null;

  updateParams: (patch: Partial<RouteParams>) => void;
  setStart: (start: [number, number] | null) => void;
  setRoutes: (routes: RouteCollection, origin: RouteOrigin | null) => void;
  selectVariant: (variant: number | null) => void;
};

export const useRouteStore = create<RouteState>()((set) => ({
  params: DEFAULT_PARAMS,
  start: null,
  routes: null,
  origin: null,
  selectedVariant: null,

  updateParams: (patch) => set((s) => ({ params: { ...s.params, ...patch } })),
  setStart: (start) => set({ start }),
  setRoutes: (routes, origin) =>
    set({ routes, origin, selectedVariant: null }),
  selectVariant: (selectedVariant) => set({ selectedVariant }),
}));
