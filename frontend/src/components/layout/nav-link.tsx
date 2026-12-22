"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";
import { isActive, type NavItem } from "./nav-items";

type NavLinkProps = {
  item: NavItem;
  /** Liên kết phụ, thụt vào dưới mục cha. */
  nested?: boolean;
  onNavigate?: () => void;
};

export function NavLink({ item: { href, label, icon: Icon }, nested = false, onNavigate }: NavLinkProps) {
  const active = isActive(usePathname(), href);
  return (
    <Link
      href={href}
      onClick={onNavigate}
      aria-current={active ? "page" : undefined}
      className={cn(
        "flex min-h-11 items-center gap-3 rounded-lg px-3 text-sm font-medium transition-colors duration-150",
        nested && "pl-12",
        active ? "bg-accent-soft text-accent-text" : "text-muted-foreground hover:bg-border/60 hover:text-foreground",
      )}
    >
      {!nested && <Icon aria-hidden size={24} strokeWidth={1.5} />}
      {label}
    </Link>
  );
}
