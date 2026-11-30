import { useQuery } from "@tanstack/react-query";
import { getSavedRoutes } from "../services/savedRoutesService";
import { useAuthStore } from "../stores/authStore";

function useSavedRoutes() {
  const userId = useAuthStore((s) => s.user?.id);
  return useQuery({
    queryKey: ["savedRoutes", userId],
    queryFn: getSavedRoutes,
    enabled: userId !== undefined,
  });
}

export default useSavedRoutes;
