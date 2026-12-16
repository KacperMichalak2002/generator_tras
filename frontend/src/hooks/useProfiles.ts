import { useQuery } from "@tanstack/react-query";
import { useMemo } from "react";
import { VEHICLES } from "../components/feature/routePanel/routeProfiles";
import { getProfiles } from "../services/profileService";
import type { Subprofile, SubprofileId, VehicleType } from "../types/route";

const NONE: Subprofile[] = [];

function useProfiles() {
  const { data, isPending, error } = useQuery({
    queryKey: ["profiles"],
    queryFn: getProfiles,
    staleTime: Infinity,
  });
  const profiles = data ?? NONE;

  return useMemo(
    () => ({
      profiles,
      isPending,
      error,
      vehicles: VEHICLES.filter((v) => profiles.some((p) => p.vehicle === v)),
      find: (id: SubprofileId) => profiles.find((p) => p.id === id),
      forVehicle: (vehicle: VehicleType) =>
        profiles.filter((p) => p.vehicle === vehicle),
    }),
    [profiles, isPending, error],
  );
}

export default useProfiles;
