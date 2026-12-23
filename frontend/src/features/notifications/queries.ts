import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { notificationsApi } from "./api";
import type { NotificationFilters } from "./types";

const NOTIFICATIONS_KEY = ["notifications"];

/** Backend tạo thông báo ở luồng nền nên phải hỏi lại định kỳ; tab đang ẩn thì ngừng hỏi (ARCHITECTURE.md §9.3). */
const POLLING = { refetchInterval: 60_000, refetchIntervalInBackground: false };

export function useUnreadCount() {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, "unread-count"],
    queryFn: ({ signal }) => notificationsApi.unreadCount(signal),
    select: ({ count }) => count,
    ...POLLING,
  });
}

/** Giữ trang cũ trên màn hình trong lúc tải trang mới. */
export function useNotifications(filters: NotificationFilters) {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, "list", filters],
    queryFn: ({ signal }) => notificationsApi.list(filters, signal),
    placeholderData: keepPreviousData,
    ...POLLING,
  });
}

function useNotificationMutation<T, R>(mutationFn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({ mutationFn, onSettled: () => client.invalidateQueries({ queryKey: NOTIFICATIONS_KEY }) });
}

export const useMarkRead = () => useNotificationMutation(notificationsApi.markRead);
export const useMarkAllRead = () => useNotificationMutation(notificationsApi.markAllRead);
