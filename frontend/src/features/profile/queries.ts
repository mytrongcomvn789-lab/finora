import { useMutation, useQueryClient } from "@tanstack/react-query";
import { CURRENT_USER_KEY } from "@/features/auth/queries";
import { profileApi } from "./api";

export function useUpdateProfile() {
  const client = useQueryClient();
  return useMutation({ mutationFn: profileApi.update, onSuccess: (user) => client.setQueryData(CURRENT_USER_KEY, user) });
}

export function useChangePassword() {
  return useMutation({ mutationFn: profileApi.changePassword });
}
