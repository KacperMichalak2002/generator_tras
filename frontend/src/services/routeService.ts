import { isAxiosError } from "axios";
import { LngLat } from "maplibre-gl";
import { apiClient } from "../api/apiClient";
import { DEFAULT_CENTER } from "../config/map";
import type { RouteCollection, RouteParams } from "../types/route";
import { parseRouteCollection } from "../utils/parseRouteCollections";

export type GenerateRoutesInput = {
  params: RouteParams;
  start: [number, number] | null;
  seed?: number;
};

export async function generateRoutes({
  params,
  start,
  seed,
}: GenerateRoutesInput): Promise<RouteCollection> {
  const [lon, lat] = start ?? LngLat.convert(DEFAULT_CENTER).toArray();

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
    if (isAxiosError(error)) {
      const detail = error.response?.data?.detail;
      throw new Error(
        typeof detail === "string"
          ? detail
          : "Brak odpowiedzi serwera. Czy backend jest uruchomiony?",
      );
    }
    throw error;
  }
}
