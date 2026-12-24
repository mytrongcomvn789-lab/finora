"use client";

import { CalendarClock, CalendarX, CircleCheckBig, CircleQuestionMark, Hourglass, KeyRound, type LucideIcon, TriangleAlert } from "lucide-react";
import Link from "next/link";
import { useMarkRead } from "@/features/notifications/queries";
import type { Notification, NotificationType } from "@/features/notifications/types";
import { useFormats } from "@/features/settings/formats";
import { formatRelativeTime } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const NEUTRAL = "bg-surface text-muted-foreground";
const ACCENT = "bg-accent-soft text-accent-text";
const ALERT = "bg-expense-soft text-expense-on-soft";

const ICONS: Record<NotificationType, { icon: LucideIcon; color: string }> = {
  BUDGET_NEAR_LIMIT: { icon: TriangleAlert, color: "bg-warning-soft text-warning" },
  BUDGET_EXCEEDED: { icon: TriangleAlert, color: ALERT },
  GOAL_COMPLETED: { icon: CircleCheckBig, color: "bg-income-soft text-income" },
  RECURRING_UPCOMING: { icon: CalendarClock, color: NEUTRAL },
  RECURRING_PENDING_CONFIRMATION: { icon: CircleQuestionMark, color: ACCENT },
  RECURRING_EXPIRED: { icon: Hourglass, color: NEUTRAL },
  RECURRING_FAILED: { icon: CalendarX, color: ALERT },
  ACCOUNT_PASSWORD_CHANGED: { icon: KeyRound, color: NEUTRAL },
  ACCOUNT_PASSWORD_RESET: { icon: KeyRound, color: NEUTRAL },
};

const ROW = "flex w-full items-start gap-3 rounded-lg px-2 py-4 text-left";
const CLICKABLE = "cursor-pointer transition-colors duration-150 hover:bg-surface";

/** Bấm vào là đánh dấu đã đọc và mở trang liên quan. */
export function NotificationItem({ item }: { item: Notification }) {
  const { mutate } = useMarkRead();
  const { id, link, isRead } = item;
  const read = () => {
    if (!isRead) mutate(id);
  };
  if (link) return <Link href={link} onClick={read} className={cn(ROW, CLICKABLE)}><Content item={item} /></Link>;
  if (!isRead) return <button type="button" onClick={read} className={cn(ROW, CLICKABLE)}><Content item={item} /></button>;
  return <div className={ROW}><Content item={item} /></div>;
}

function Content({ item: { type, title, body, isRead, createdAt } }: { item: Notification }) {
  const { dateFormat } = useFormats();
  const { icon: Icon, color } = ICONS[type];
  return (
    <>
      <span className={cn("flex size-10 shrink-0 items-center justify-center rounded-full", color)}><Icon aria-hidden size={20} strokeWidth={1.5} /></span>
      <span className="flex min-w-0 flex-1 flex-col gap-1 text-sm">
        <span className={cn("wrap-anywhere", isRead ? "text-muted-foreground" : "font-medium")}>{title}</span>
        <span className="wrap-anywhere text-muted-foreground">{body}</span>
        <time dateTime={createdAt} className="text-xs text-muted-foreground">{formatRelativeTime(createdAt, dateFormat)}</time>
      </span>
      {!isRead && <span className="mt-1.5 size-2 shrink-0 rounded-full bg-accent-solid"><span className="sr-only">{vi.notifications.unread}</span></span>}
    </>
  );
}
