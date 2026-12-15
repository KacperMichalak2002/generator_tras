import { useMutation, useQueryClient } from "@tanstack/react-query";
import { saveRoute } from "../services/savedRoutesService";

function useSaveRoute() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: saveRoute,
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["savedRoutes"] }),
  });
}

export default useSaveRoute;
