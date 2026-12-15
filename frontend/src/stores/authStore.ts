import { create } from "zustand";
import { persist } from "zustand/middleware";
import { queryClient } from "../api/queryClient";
import type { User } from "../types/user";
import { isTokenExpired } from "../utils/jwt";
import { useRouteStore } from "./routeStore";

type AuthState = {
  token: string | null;
  user: User | null;

  setSession: (token: string, user: User) => void;
  setUser: (user: User) => void;
  logout: () => void;
};

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      user: null,

      setSession: (token, user) => set({ token, user }),
      setUser: (user) => set({ user }),
      logout: () => {
        set({ token: null, user: null });
        queryClient.clear();
        useRouteStore.getState().clearRoutes();
      },
    }),
    {
      name: "auth",
      partialize: ({ token, user }) => ({ token, user }),
    },
  ),
);

const storedToken = useAuthStore.getState().token;
if (storedToken && isTokenExpired(storedToken)) {
  useAuthStore.getState().logout();
}
