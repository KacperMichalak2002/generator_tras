import { useMutation } from "@tanstack/react-query";
import { register } from "../services/authService";
import { useAuthStore } from "../stores/authStore";

function useRegister() {
  return useMutation({
    mutationFn: register,
    onSuccess: ({ token, user }) =>
      useAuthStore.getState().setSession(token, user),
  });
}

export default useRegister;
