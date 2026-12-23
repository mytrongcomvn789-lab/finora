"use client";

import { Bell } from "lucide-react";
import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { useUnreadCount } from "@/features/notifications/queries";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const MAX_SHOWN = 99;

/** Không tải được số chưa đọc thì chỉ không hiện số; chuông vẫn mở được trang Thông báo. */
export function NotificationBell() {
  const { data: count = 0 } = useUnreadCount();
  return (
    <Link
      href="/notifications"
      aria-label={count > 0 ? vi.notifications.unreadCount(count) : vi.nav.notifications}
      className={cn(buttonVariants({ variant: "ghost" }), "size-11 px-0")}
    >
      <Bell aria-hidden size={20} strokeWidth={1.5} />
      {count > 0 && (
        <span aria-hidden className="absolute top-0.5 left-1/2 flex h-5 min-w-5 items-center justify-center rounded-full border-2 border-background bg-expense-solid px-1 text-xs leading-none font-medium text-white tabular-nums">
          {count > MAX_SHOWN ? `${MAX_SHOWN}+` : count}
        </span>
      )}
    </Link>
  );
}
