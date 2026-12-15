import { useMutation, useQueryClient } from "@tanstack/react-query";
import { renameSavedRoute } from "../services/savedRoutesService";

function useRenameRoute() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, name }: { id: number; name: string }) =>
      renameSavedRoute(id, name),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["savedRoutes"] }),
  });
}

export default useRenameRoute;
