// Icon là hàm, không truyền được từ Server Component sang NavLink nên cả thanh bên chạy ở client
"use client";

import Link from "next/link";
import { vi } from "@/messages/vi";
import { AccountPanel } from "./account-panel";
import { MAIN_NAV, NAV } from "./nav-items";
import { NavLink } from "./nav-link";

/** Từ `lg` trở lên. */
export function Sidebar() {
  return (
    <aside className="fixed inset-y-0 left-0 hidden w-60 flex-col border-r bg-surface lg:flex">
      <Link href={NAV.dashboard.href} className="flex h-16 shrink-0 items-center px-6 text-lg font-semibold tracking-tight">
        {vi.app.name}
      </Link>
      <nav aria-label={vi.nav.main} className="flex-1 overflow-y-auto px-3 py-2">
        <ul className="flex flex-col gap-0.5">
          {MAIN_NAV.map((item) => (
            <li key={item.href}><NavLink item={item} /></li>
          ))}
          <li><NavLink item={NAV.categories} nested /></li>
        </ul>
      </nav>
      <div className="border-t p-3">
        <NavLink item={NAV.profile} />
        <AccountPanel />
      </div>
    </aside>
  );
}
