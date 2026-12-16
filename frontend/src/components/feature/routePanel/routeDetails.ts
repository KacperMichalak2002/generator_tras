import type { FeatureCollection, LineString } from "geojson";
import type { RouteCollection, RouteRun } from "../../../types/route";

type RouteFeature = RouteCollection["features"][number];

export type DetailMode = "surface" | "road";

type Category = { label: string; color: string };

export const DETAIL_MODES: Record<
  DetailMode,
  { label: string; categories: Record<string, Category> }
> = {
  surface: {
    label: "Nawierzchnia",
    categories: {
      asphalt: { label: "Asfalt", color: "#374151" },
      paved: { label: "Kostka, beton", color: "#7c3aed" },
      gravel: { label: "Szuter", color: "#d97706" },
      dirt: { label: "Gruntowa", color: "#7c2d12" },
      unknown: { label: "Nieznana", color: "#a3a3a3" },
    },
  },
  road: {
    label: "Typ drogi",
    categories: {
      cycleway: { label: "Droga rowerowa", color: "#16a34a" },
      bike_lane: { label: "Pas rowerowy", color: "#84cc16" },
      main: { label: "Droga główna", color: "#dc2626" },
      local: { label: "Droga lokalna", color: "#2563eb" },
      track: { label: "Droga gruntowa", color: "#a16207" },
      path: { label: "Ścieżka", color: "#c026d3" },
    },
  },
};

export const DETAIL_MODE_KEYS = Object.keys(DETAIL_MODES) as DetailMode[];

export function category(mode: DetailMode, code: string): Category {
  return (
    DETAIL_MODES[mode].categories[code] ?? { label: code, color: "#a3a3a3" }
  );
}

export function runsOf(
  feature: RouteFeature,
  mode: DetailMode,
): RouteRun[] | undefined {
  return mode === "surface"
    ? feature.properties.surfaceRuns
    : feature.properties.roadRuns;
}

export function sharesOf(
  feature: RouteFeature,
  mode: DetailMode,
): [string, number][] {
  const shares =
    mode === "surface"
      ? feature.properties.surfaceShares
      : feature.properties.roadShares;
  return Object.entries(shares ?? {});
}

export function hasDetails(routes: RouteCollection): boolean {
  return routes.features.some((f) => f.properties.surfaceRuns !== undefined);
}

export function detailFeatures(
  feature: RouteFeature,
  mode: DetailMode,
): FeatureCollection<LineString, { color: string }> {
  const coordinates = feature.geometry.coordinates;
  return {
    type: "FeatureCollection",
    features: (runsOf(feature, mode) ?? []).map(([code, from, to]) => ({
      type: "Feature",
      properties: { color: category(mode, code).color },
      geometry: {
        type: "LineString",
        coordinates: coordinates.slice(from, to + 1),
      },
    })),
  };
}
