import { useMutation } from "@tanstack/react-query";
import { login } from "../services/authService";
import { useAuthStore } from "../stores/authStore";

function useLogin() {
  return useMutation({
    mutationFn: login,
    onSuccess: ({ token, user }) =>
      useAuthStore.getState().setSession(token, user),
  });
}

export default useLogin;
