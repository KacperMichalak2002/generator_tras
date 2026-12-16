import { apiClient } from "../api/apiClient";
import type { Subprofile } from "../types/route";
import { toApiError } from "../utils/apiError";

export async function getProfiles(): Promise<Subprofile[]> {
  try {
    const { data } = await apiClient.get<Subprofile[]>("/routes/profiles");
    return data;
  } catch (error) {
    throw toApiError(error);
  }
}
