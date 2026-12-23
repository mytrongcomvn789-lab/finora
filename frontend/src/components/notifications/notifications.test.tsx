import { focusManager, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { notificationsApi } from "@/features/notifications/api";
import type { Notification } from "@/features/notifications/types";
import { settingsApi } from "@/features/settings/api";
import type { Settings } from "@/features/settings/types";
import { NotificationBell } from "./notification-bell";
import { NotificationItem } from "./notification-item";

const ITEM: Notification = {
  id: 5, type: "BUDGET_EXCEEDED", title: "Vượt ngân sách Ăn uống", body: "Đã chi 1.200.000 ₫", link: "/budgets/7", isRead: false, createdAt: "2026-01-02T03:04:00Z",
};
const show = (node: React.ReactNode) =>
  render(<QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>{node}</QueryClientProvider>);

beforeEach(() => void vi.spyOn(settingsApi, "get").mockResolvedValue({ dateFormat: "DD_MM_YYYY" } as Settings));
afterEach(() => {
  vi.useRealTimers();
  focusManager.setFocused(undefined);
});

it.each([[0, "Thông báo", ""], [3, "3 thông báo chưa đọc", "3"], [120, "120 thông báo chưa đọc", "99+"]])("chuông có %i chưa đọc", async (count, name, shown) => {
  vi.spyOn(notificationsApi, "unreadCount").mockResolvedValue({ count });
  show(<NotificationBell />);
  await waitFor(() => expect(notificationsApi.unreadCount).toHaveBeenCalled());
  expect(await screen.findByRole("link", { name })).toHaveTextContent(new RegExp(`^${shown.replace("+", "\\+")}$`));
});

it("chuông hỏi lại mỗi 60 giây, tab ẩn thì ngừng", async () => {
  vi.useFakeTimers();
  focusManager.setFocused(true);
  const count = vi.spyOn(notificationsApi, "unreadCount").mockResolvedValue({ count: 1 });
  count.mockClear();
  show(<NotificationBell />);
  const pass = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms));
  await pass(1_000);
  expect(count).toHaveBeenCalledTimes(1);
  await pass(60_000);
  expect(count).toHaveBeenCalledTimes(2);
  focusManager.setFocused(false);
  await pass(180_000);
  expect(count).toHaveBeenCalledTimes(2);
});

it("bấm thông báo chưa đọc: mở trang liên quan và đánh dấu đã đọc", () => {
  const markRead = vi.spyOn(notificationsApi, "markRead").mockResolvedValue({ ...ITEM, isRead: true });
  markRead.mockClear();
  show(<NotificationItem item={ITEM} />);
  const link = screen.getByRole("link", { name: /Vượt ngân sách Ăn uống.*02\/01\/2026 10:04.*Chưa đọc/ });
  expect(link).toHaveAttribute("href", "/budgets/7");
  fireEvent.click(link);
  return waitFor(() => expect(markRead).toHaveBeenCalledWith(5, expect.anything()));
});

it("đã đọc thì không gọi lại API; không có liên kết thì chỉ là chữ", () => {
  const markRead = vi.spyOn(notificationsApi, "markRead").mockResolvedValue(ITEM);
  markRead.mockClear();
  show(<><NotificationItem item={{ ...ITEM, isRead: true }} /><NotificationItem item={{ ...ITEM, id: 6, title: "Tin cũ", link: null, isRead: true }} /></>);
  fireEvent.click(screen.getByRole("link"));
  expect(markRead).not.toHaveBeenCalled();
  expect(screen.queryByText("Chưa đọc")).not.toBeInTheDocument();
  expect(screen.getByText("Tin cũ").closest("a, button")).toBeNull();
});
