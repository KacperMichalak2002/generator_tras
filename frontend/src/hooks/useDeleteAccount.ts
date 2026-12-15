import { useMutation } from "@tanstack/react-query";
import { deleteAccount } from "../services/authService";

function useDeleteAccount() {
  return useMutation({ mutationFn: deleteAccount });
}

export default useDeleteAccount;
