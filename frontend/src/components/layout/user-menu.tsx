"use client";

import { ChevronsUpDown, LogOut } from "lucide-react";
import { useId, useRef } from "react";
import { Avatar } from "@/components/common/avatar";
import { Button } from "@/components/ui/button";
import { useCurrentUser, useLogout } from "@/features/auth/queries";
import { vi } from "@/messages/vi";
import { NAV } from "./nav-items";
import { NavLink } from "./nav-link";

/** Menu ở cuối thanh bên. `popover` của trình duyệt tự đóng bằng Esc hoặc khi bấm ra ngoài. */
export function UserMenu() {
  const id = useId();
  const menu = useRef<HTMLDivElement>(null);
  const { data: user } = useCurrentUser();
  const logout = useLogout();
  return (
    <>
      <button
        type="button"
        popoverTarget={id}
        className="flex w-full cursor-pointer items-center gap-3 rounded-lg p-2 text-left transition-colors duration-150 hover:bg-border/60"
      >
        <Avatar initials={user?.initials} />
        <span className="min-w-0 flex-1 truncate text-sm font-medium">
          <span className="sr-only">{user ? `${vi.nav.account}: ` : vi.nav.account}</span>
          {user?.fullName}
        </span>
        <ChevronsUpDown aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
      </button>
      <div
        ref={menu}
        id={id}
        popover="auto"
        className="fixed inset-auto bottom-19 left-3 w-54 rounded-2xl border bg-card p-2 text-foreground shadow-popover"
      >
        <p className="truncate px-3 py-2 text-sm text-muted-foreground">{user?.email}</p>
        <NavLink item={NAV.profile} onNavigate={() => menu.current?.hidePopover()} />
        <Button
          variant="ghost"
          loading={logout.isPending || logout.isSuccess}
          onClick={() => logout.mutate()}
          className="h-11 w-full justify-start px-3 text-muted-foreground hover:bg-border/60 hover:text-foreground"
        >
          <LogOut aria-hidden size={24} strokeWidth={1.5} />
          <span className="pl-1">{vi.auth.logout}</span>
        </Button>
        {logout.isError && <p role="alert" className="px-3 py-2 text-sm text-expense">{logout.error.message}</p>}
      </div>
    </>
  );
}
