import type { ReactNode } from "react";
import { Navigate, useLocation } from "react-router";
import { useAuthStore } from "../stores/authStore";

function RequireAuth({ children }: { children: ReactNode }) {
  const user = useAuthStore((s) => s.user);
  const location = useLocation();

  if (!user) {
    return (
      <Navigate to="/logowanie" replace state={{ from: location.pathname }} />
    );
  }
  return children;
}

export default RequireAuth;
