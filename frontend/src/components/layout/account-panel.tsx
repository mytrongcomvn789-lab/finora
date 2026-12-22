"use client";

import { LogOut } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useCurrentUser, useLogout } from "@/features/auth/queries";
import { vi } from "@/messages/vi";

/** Người đang đăng nhập và nút đăng xuất. Menu người dùng đầy đủ (ảnh, tuỳ chọn) làm ở G2-9. */
export function AccountPanel() {
  const { data: user } = useCurrentUser();
  const logout = useLogout();
  return (
    <div className="flex flex-wrap items-center gap-3 pl-3">
      <div className="min-w-0 flex-1 text-sm">
        <p className="truncate font-medium">{user?.fullName}</p>
        <p className="truncate text-muted-foreground">{user?.email}</p>
      </div>
      <Button
        variant="ghost"
        aria-label={vi.auth.logout}
        title={vi.auth.logout}
        loading={logout.isPending || logout.isSuccess}
        onClick={() => logout.mutate()}
        className="size-11 px-0"
      >
        <LogOut aria-hidden size={20} strokeWidth={1.5} />
      </Button>
      {logout.isError && <p role="alert" className="basis-full text-sm text-expense">{logout.error.message}</p>}
    </div>
  );
}
