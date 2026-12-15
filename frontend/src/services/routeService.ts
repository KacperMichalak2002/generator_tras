import { LngLat } from "maplibre-gl";
import { apiClient } from "../api/apiClient";
import { DEFAULT_CENTER } from "../config/map";
import type { RouteCollection, RouteParams } from "../types/route";
import { toApiError } from "../utils/apiError";
import { parseRouteCollection } from "../utils/parseRouteCollections";

export type GenerateRoutesInput = {
  params: RouteParams;
  start: [number, number] | null;
  seed?: number;
};

export function resolveStart(start: [number, number] | null): [number, number] {
  return start ?? LngLat.convert(DEFAULT_CENTER).toArray();
}

export async function generateRoutes({
  params,
  start,
  seed,
}: GenerateRoutesInput): Promise<RouteCollection> {
  const [lon, lat] = resolveStart(start);

  try {
    const { data } = await apiClient.post<unknown>(
      "/routes/loop",
      {
        lat,
        lon,
        subprofile: params.subprofile,
        distanceKm: params.distanceKm,
        curviness: params.curviness,
        avoidMainRoads: params.avoidMainRoads,
        seed,
      },
      { timeout: 30_000 },
    );
    return parseRouteCollection(data);
  } catch (error) {
    throw toApiError(error);
  }
}
