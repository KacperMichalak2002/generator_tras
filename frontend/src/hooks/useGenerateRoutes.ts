import { useMutation } from "@tanstack/react-query";
import { generateRoutes } from "../services/routeService";
import { useRouteStore } from "../stores/routeStore";
import type { RouteParams } from "../types/route";

function useGenerateRoutes() {
  const mutation = useMutation({
    mutationFn: generateRoutes,
    onSuccess: (data) => useRouteStore.getState().setRoutes(data),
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
