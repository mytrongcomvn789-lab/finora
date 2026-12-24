"use client";

import { Plus } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { NotificationBell } from "@/components/notifications/notification-bell";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { sectionTitle } from "./nav-items";

export function Topbar() {
  const pathname = usePathname();
  return (
    <header className="sticky top-(--offline-banner) z-10 flex h-16 items-center gap-3 border-b bg-background px-4 md:px-8">
      {/* Tên trang đã có trong thẻ h1, đây chỉ là bản hiển thị trên màn hình nhỏ */}
      <p aria-hidden className="truncate text-lg font-semibold tracking-tight lg:hidden">{sectionTitle(pathname) ?? vi.app.name}</p>
      <div className="ml-auto flex items-center gap-3">
        <NotificationBell />
        <Link href="/transactions/new" className={cn(buttonVariants({ variant: "primary" }), "hidden lg:inline-flex")}>
          <Plus aria-hidden size={20} strokeWidth={1.5} />
          {vi.nav.addTransaction}
        </Link>
      </div>
    </header>
  );
}
