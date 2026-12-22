import { api } from "@/lib/api-client";
import type { EditableSettings, Settings } from "./types";

export const settingsApi = {
  get: (signal?: AbortSignal) => api.get<Settings>("/settings", { signal }),
  update: ({ theme, dateFormat, numberFormat, defaultWalletId, notifications }: EditableSettings) =>
    api.put<Settings>("/settings", { theme, dateFormat, numberFormat, defaultWalletId, notifications }),
};
