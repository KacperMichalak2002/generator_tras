import { useMutation } from "@tanstack/react-query";
import { generateRoutes, resolveStart } from "../services/routeService";
import { useRouteStore } from "../stores/routeStore";
import type { RouteParams } from "../types/route";

function useGenerateRoutes() {
  const mutation = useMutation({
    mutationFn: generateRoutes,
    onSuccess: (data, { params, start }) =>
      useRouteStore.getState().setRoutes(data, {
        subprofile: params.subprofile,
        distanceKm: params.distanceKm,
        start: resolveStart(start),
      }),
  });

  return {
    generate: (params: RouteParams, seed?: number) =>
      mutation.mutate({
        params,
        start: useRouteStore.getState().start,
        seed,
      }),
    isPending: mutation.isPending,
    error: mutation.error,
  };
}

export default useGenerateRoutes;
