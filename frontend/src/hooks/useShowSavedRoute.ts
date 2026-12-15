import { useMutation } from "@tanstack/react-query";
import { getSavedRoute } from "../services/savedRoutesService";
import { useRouteStore } from "../stores/routeStore";

function useShowSavedRoute() {
  return useMutation({
    mutationFn: getSavedRoute,
    onSuccess: (route) =>
      useRouteStore.getState().setRoutes(
        {
          type: "FeatureCollection",
          features: [
            {
              type: "Feature",
              properties: {
                lengthKm: route.distanceKm,
                seed: route.seed ?? undefined,
              },
              geometry: route.geometry,
            },
          ],
        },
        null,
      ),
  });
}

export default useShowSavedRoute;
