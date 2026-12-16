import { useMutation } from "@tanstack/react-query";
import { generateRoutes, resolveStart } from "../services/routeService";
import { useRouteStore, type RouteOrigin } from "../stores/routeStore";
import type { RouteParams } from "../types/route";

function useGenerateRoutes() {
  const mutation = useMutation({
    mutationFn: generateRoutes,
    onSuccess: (data, { params, start }) =>
      useRouteStore.getState().setRoutes(data, {
        subprofile: params.subprofile,
        distanceKm: params.distanceKm,
        start: resolveStart(start),
        params,
      }),
  });

  return {
    generate: (params: RouteParams, seed?: number) =>
      mutation.mutate({
        params,
        start: useRouteStore.getState().start,
        seed,
      }),
    regenerate: (origin: RouteOrigin) =>
      mutation.mutate({ params: origin.params, start: origin.start }),
    isPending: mutation.isPending,
    error: mutation.error,
  };
}

export default useGenerateRoutes;
