import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { getMe } from "../services/authService";
import { useAuthStore } from "../stores/authStore";

function useSessionCheck() {
  const token = useAuthStore((s) => s.token);
  const { data } = useQuery({
    queryKey: ["me", token],
    queryFn: getMe,
    enabled: token !== null,
    staleTime: Infinity,
  });

  useEffect(() => {
    if (data) useAuthStore.getState().setUser(data);
  }, [data]);
}

export default useSessionCheck;
