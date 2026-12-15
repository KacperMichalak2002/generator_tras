import type { LineString } from "geojson";
import { apiClient } from "../api/apiClient";
import { vehicleOf } from "../components/feature/routePanel/routeProfiles";
import type { SubprofileId } from "../types/route";
import type {
  SavedRoute,
  SavedRouteDetails,
  SavedRouteSummary,
} from "../types/savedRoute";
import { toApiError } from "../utils/apiError";

async function request<T>(send: () => Promise<{ data: T }>): Promise<T> {
  try {
    const { data } = await send();
    return data;
  } catch (error) {
    throw toApiError(error);
  }
}

export async function getSavedRoutes(): Promise<SavedRoute[]> {
  const routes = await request(() =>
    apiClient.get<SavedRouteSummary[]>("/me/routes"),
  );
  return routes.map((r) => ({ ...r, vehicle: vehicleOf(r.subprofile) }));
}

export function getSavedRoute(id: number): Promise<SavedRouteDetails> {
  return request(() => apiClient.get<SavedRouteDetails>(`/me/routes/${id}`));
}

export function renameSavedRoute(
  id: number,
  name: string,
): Promise<SavedRouteDetails> {
  return request(() =>
    apiClient.patch<SavedRouteDetails>(`/me/routes/${id}`, { name }),
  );
}

export async function deleteSavedRoute(id: number): Promise<void> {
  await request(() => apiClient.delete(`/me/routes/${id}`));
}

export type SaveRouteInput = {
  name: string;
  subprofile: SubprofileId;
  distanceKm: number;
  startLat: number;
  startLon: number;
  seed: number | null;
  geometry: LineString;
};

export function saveRoute(input: SaveRouteInput): Promise<SavedRouteDetails> {
  return request(() => apiClient.post<SavedRouteDetails>("/me/routes", input));
}
