"use client";

import { Menu, X } from "lucide-react";
import { useRef } from "react";
import { Button } from "@/components/ui/button";
import { vi } from "@/messages/vi";
import { AccountPanel } from "./account-panel";
import { MOBILE_MENU_NAV } from "./nav-items";
import { NavLink } from "./nav-link";

/** `<dialog>` của trình duyệt tự giữ focus bên trong, đóng bằng Esc và trả focus về nút mở. */
export function MobileMenuSheet({ triggerClassName }: { triggerClassName: string }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const close = () => dialog.current?.close();

  return (
    <>
      <button type="button" aria-haspopup="dialog" onClick={() => dialog.current?.showModal()} className={triggerClassName}>
        <Menu aria-hidden size={24} strokeWidth={1.5} />
        {vi.nav.menu}
      </button>
      <dialog
        ref={dialog}
        aria-label={vi.nav.menu}
        // Nội dung phủ kín dialog, nên bấm trúng chính dialog nghĩa là bấm vào nền mờ
        onClick={(event) => event.target === event.currentTarget && close()}
        className="mt-auto mb-0 w-full max-w-none overscroll-contain rounded-t-2xl border-t bg-card text-foreground shadow-popover backdrop:bg-black/40 lg:hidden"
      >
        <div className="p-4 pb-[calc(1rem+env(safe-area-inset-bottom))]">
          <div className="mb-2 flex items-center justify-between pl-3">
            <h2 className="text-lg font-semibold">{vi.nav.menu}</h2>
            <Button variant="ghost" aria-label={vi.nav.closeMenu} onClick={close} className="size-11 px-0">
              <X aria-hidden size={20} strokeWidth={1.5} />
            </Button>
          </div>
          <nav aria-label={vi.nav.more}>
            <ul className="flex flex-col gap-0.5">
              {MOBILE_MENU_NAV.map((item) => (
                <li key={item.href}><NavLink item={item} onNavigate={close} /></li>
              ))}
            </ul>
          </nav>
          <div className="mt-2 border-t pt-2"><AccountPanel /></div>
        </div>
      </dialog>
    </>
  );
}
