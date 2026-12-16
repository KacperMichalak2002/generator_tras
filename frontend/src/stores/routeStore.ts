import { create } from "zustand";
import type { DetailMode } from "../components/feature/routePanel/routeDetails";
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
  params: RouteParams;
};

type RouteState = {
  params: RouteParams;
  start: [number, number] | null;
  routes: RouteCollection | null;
  origin: RouteOrigin | null;
  selectedVariant: number | null;
  savedVariants: number[];
  detailMode: DetailMode;

  updateParams: (patch: Partial<RouteParams>) => void;
  setStart: (start: [number, number] | null) => void;
  setRoutes: (routes: RouteCollection, origin: RouteOrigin | null) => void;
  clearRoutes: () => void;
  selectVariant: (variant: number | null) => void;
  markVariantSaved: (routes: RouteCollection, variant: number) => void;
  setDetailMode: (mode: DetailMode) => void;
};

export const useRouteStore = create<RouteState>()((set) => ({
  params: DEFAULT_PARAMS,
  start: null,
  routes: null,
  origin: null,
  selectedVariant: null,
  savedVariants: [],
  detailMode: "surface",

  updateParams: (patch) => set((s) => ({ params: { ...s.params, ...patch } })),
  setStart: (start) => set({ start }),
  setRoutes: (routes, origin) =>
    set({ routes, origin, selectedVariant: null, savedVariants: [] }),
  clearRoutes: () =>
    set({ routes: null, origin: null, selectedVariant: null, savedVariants: [] }),
  selectVariant: (selectedVariant) => set({ selectedVariant }),
  markVariantSaved: (routes, variant) =>
    set((s) =>
      s.routes === routes && !s.savedVariants.includes(variant)
        ? { savedVariants: [...s.savedVariants, variant] }
        : {},
    ),
  setDetailMode: (detailMode) => set({ detailMode }),
}));
