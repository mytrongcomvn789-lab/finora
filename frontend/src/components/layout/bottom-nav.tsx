"use client";

import { Plus } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { MobileMenuSheet } from "./mobile-menu-sheet";
import { isActive, MOBILE_MENU_NAV, NAV, type NavItem } from "./nav-items";

const tabClass = (active: boolean) =>
  cn(
    "flex h-16 w-full cursor-pointer flex-col items-center justify-center gap-1 text-xs font-medium transition-colors duration-150",
    active ? "text-accent-text" : "text-muted-foreground",
  );

function Tab({ item: { href, label, icon: Icon }, pathname }: { item: NavItem; pathname: string }) {
  const active = isActive(pathname, href);
  return (
    <Link href={href} aria-current={active ? "page" : undefined} className={tabClass(active)}>
      <Icon aria-hidden size={24} strokeWidth={1.5} />
      {label}
    </Link>
  );
}

export function BottomNav() {
  const pathname = usePathname();
  return (
    <div className="fixed inset-x-0 bottom-0 z-10 border-t bg-background pb-[env(safe-area-inset-bottom)] lg:hidden">
      <nav aria-label={vi.nav.main}>
        <ul className="grid grid-cols-5 items-center">
          <li><Tab item={NAV.dashboard} pathname={pathname} /></li>
          <li><Tab item={NAV.transactions} pathname={pathname} /></li>
          <li className="flex justify-center">
            <Link
              href="/transactions/new"
              aria-label={vi.nav.addTransaction}
              className="flex size-12 items-center justify-center rounded-full bg-accent-solid text-white transition-colors duration-150 hover:bg-accent-hover"
            >
              <Plus aria-hidden size={24} strokeWidth={1.5} />
            </Link>
          </li>
          <li><Tab item={NAV.budgets} pathname={pathname} /></li>
          <li>
            <MobileMenuSheet triggerClassName={tabClass(MOBILE_MENU_NAV.some(({ href }) => isActive(pathname, href)))} />
          </li>
        </ul>
      </nav>
    </div>
  );
}
