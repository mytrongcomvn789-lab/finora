"use client";

import { Bell, Plus } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { NAV, sectionTitle } from "./nav-items";

/** Số thông báo chưa đọc thêm khi có API thông báo. */
export function Topbar() {
  const pathname = usePathname();
  return (
    <header className="sticky top-0 z-10 flex h-16 items-center gap-3 border-b bg-background px-4 md:px-8">
      {/* Tên trang đã có trong thẻ h1, đây chỉ là bản hiển thị trên màn hình nhỏ */}
      <p aria-hidden className="truncate text-lg font-semibold tracking-tight lg:hidden">{sectionTitle(pathname) ?? vi.app.name}</p>
      <div className="ml-auto flex items-center gap-3">
        <Link
          href={NAV.notifications.href}
          aria-label={vi.nav.notifications}
          className={cn(buttonVariants({ variant: "ghost" }), "size-11 px-0")}
        >
          <Bell aria-hidden size={20} strokeWidth={1.5} />
        </Link>
        <Link href="/transactions/new" className={cn(buttonVariants({ variant: "primary" }), "hidden lg:inline-flex")}>
          <Plus aria-hidden size={20} strokeWidth={1.5} />
          {vi.nav.addTransaction}
        </Link>
      </div>
    </header>
  );
}
