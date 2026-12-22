import { api } from "@/lib/api-client";
import type { ForgotPasswordValues, LoginValues, RegisterValues, ResetPasswordValues } from "./schemas";
import type { CurrentUser } from "./types";

export const authApi = {
  me: (signal?: AbortSignal) => api.get<CurrentUser>("/auth/me", { signal }),
  login: (values: LoginValues) => api.post<CurrentUser>("/auth/login", values),
  register: (values: RegisterValues) => api.post<CurrentUser>("/auth/register", values),
  forgotPassword: (values: ForgotPasswordValues) => api.post<void>("/auth/forgot-password", values),
  resetPassword: (values: ResetPasswordValues & { token: string }) => api.post<void>("/auth/reset-password", values),
  logout: () => api.post<void>("/auth/logout"),
};
