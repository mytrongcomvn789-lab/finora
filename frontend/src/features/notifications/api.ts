import { api } from "@/lib/api-client";
import type { PageResponse } from "@/lib/page";
import type { Notification, NotificationFilters } from "./types";

const BASE = "/notifications";

export const notificationsApi = {
  list: ({ unreadOnly, page }: NotificationFilters, signal?: AbortSignal) =>
    api.get<PageResponse<Notification>>(BASE, { query: { isRead: unreadOnly ? false : undefined, page }, signal }),
  unreadCount: (signal?: AbortSignal) => api.get<{ count: number }>(`${BASE}/unread-count`, { signal }),
  markRead: (id: number) => api.patch<Notification>(`${BASE}/${id}/read`),
  markAllRead: () => api.patch<{ updated: number }>(`${BASE}/read-all`),
};
