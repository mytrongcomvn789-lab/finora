"use client";

import { Bell, CheckCheck } from "lucide-react";
import { useSearchParams } from "next/navigation";
import { useCallback } from "react";
import { toast } from "sonner";
import { Pagination } from "@/components/common/pagination";
import { SegmentedControl } from "@/components/common/segmented-control";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { useMarkAllRead, useNotifications, useUnreadCount } from "@/features/notifications/queries";
import type { NotificationFilters } from "@/features/notifications/types";
import { usePageInRange } from "@/lib/use-page-in-range";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { NotificationItem } from "./notification-item";

const text = vi.notifications;
const TABS = [{ value: "all", label: text.all }, { value: "unread", label: text.unread }] as const;

/** Tab và số trang nằm trên thanh địa chỉ: mở một thông báo rồi quay lại vẫn đúng chỗ cũ. */
export function NotificationsView() {
  const search = useSearchParams();
  const unreadOnly = search.get("tab") === "unread";
  const page = /^\d{1,6}$/.test(search.get("page") ?? "") ? Number(search.get("page")) : 0;
  const { data: unreadCount = 0 } = useUnreadCount();
  const markAllRead = useMarkAllRead();

  const show = useCallback((next: NotificationFilters) => {
    const params = new URLSearchParams();
    if (next.unreadOnly) params.set("tab", "unread");
    if (next.page > 0) params.set("page", String(next.page));
    window.history.replaceState(null, "", params.size > 0 ? `/notifications?${params}` : "/notifications");
  }, []);
  const changePage = useCallback((next: number) => show({ unreadOnly, page: next }), [show, unreadOnly]);

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <SegmentedControl label={text.filter} options={TABS} value={unreadOnly ? "unread" : "all"} onChange={(tab) => show({ unreadOnly: tab === "unread", page: 0 })} />
        <Button
          variant="secondary"
          disabled={unreadCount === 0}
          loading={markAllRead.isPending}
          onClick={() => markAllRead.mutate(undefined, { onError: (error) => toast.error(error.message) })}
          className="max-md:h-11"
        >
          <CheckCheck aria-hidden size={20} strokeWidth={1.5} />
          {text.markAllRead}
        </Button>
      </div>
      <section aria-label={vi.nav.notifications} className="rounded-2xl border bg-card px-4 py-2 shadow-card">
        <List filters={{ unreadOnly, page }} onPageChange={changePage} />
      </section>
    </div>
  );
}

function List({ filters, onPageChange }: { filters: NotificationFilters; onPageChange: (page: number) => void }) {
  const { data, error, isPending, isPlaceholderData, refetch } = useNotifications(filters);
  usePageInRange(isPlaceholderData ? undefined : data, filters.page, onPageChange);

  if (isPending) return <div className="flex flex-col gap-3 py-2">{[1, 2, 3, 4].map((key) => <SkeletonBlock key={key} className="h-20" />)}</div>;
  if (!data) return <div className="py-2"><ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} /></div>;
  if (data.totalElements === 0) {
    return filters.unreadOnly
      ? <EmptyState bare icon={CheckCheck} title={text.noneUnread} description={text.noneUnreadHint} />
      : <EmptyState bare icon={Bell} title={text.empty} description={text.emptyHint} />;
  }
  return (
    <div aria-busy={isPlaceholderData} className={cn("transition-opacity duration-150", isPlaceholderData && "opacity-60")}>
      <ul className="divide-y">{data.items.map((item) => <li key={item.id} className="py-1"><NotificationItem item={item} /></li>)}</ul>
      <Pagination page={data} onChange={onPageChange} />
    </div>
  );
}
