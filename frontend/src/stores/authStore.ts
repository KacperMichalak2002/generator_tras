import { create } from "zustand";
import type { User } from "../types/user";

type AuthState = {
  user: User | null;

  login: (email: string) => void;
  register: (name: string, email: string) => void;
  logout: () => void;
};

function nameFromEmail(email: string): string {
  const local = email.split("@")[0] || "Użytkownik";
  return local.charAt(0).toUpperCase() + local.slice(1);
}

export const useAuthStore = create<AuthState>()((set) => ({
  user: null,

  login: (email) =>
    set({ user: { id: "demo", name: nameFromEmail(email), email } }),
  register: (name, email) =>
    set({
      user: { id: "demo", name: name.trim() || nameFromEmail(email), email },
    }),
  logout: () => set({ user: null }),
}));
