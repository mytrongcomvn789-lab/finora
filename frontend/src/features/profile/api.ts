import type { CurrentUser } from "@/features/auth/types";
import { api } from "@/lib/api-client";
import type { ChangePasswordValues, ProfileValues } from "./schemas";

export const profileApi = {
  update: (values: ProfileValues) => api.put<CurrentUser>("/users/me", values),
  changePassword: (values: ChangePasswordValues) => api.put<void>("/users/me/password", values),
};
