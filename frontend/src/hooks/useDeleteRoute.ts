import { useMutation, useQueryClient } from "@tanstack/react-query";
import { deleteSavedRoute } from "../services/savedRoutesService";

function useDeleteRoute() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteSavedRoute,
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["savedRoutes"] }),
  });
}

export default useDeleteRoute;
