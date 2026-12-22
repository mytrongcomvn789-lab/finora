import { api } from "@/lib/api-client";
import type { LoginValues, RegisterValues } from "./schemas";
import type { CurrentUser } from "./types";

export const authApi = {
  me: (signal?: AbortSignal) => api.get<CurrentUser>("/auth/me", { signal }),
  login: (values: LoginValues) => api.post<CurrentUser>("/auth/login", values),
  register: (values: RegisterValues) => api.post<CurrentUser>("/auth/register", values),
  logout: () => api.post<void>("/auth/logout"),
};
