"use client";

import { EllipsisVertical, type LucideIcon } from "lucide-react";
import { useId, useRef } from "react";
import { Button, buttonVariants } from "@/components/ui/button";
import { popoverClass } from "@/components/ui/popover";
import { cn } from "@/lib/utils";

export type MenuAction = { label: string; icon: LucideIcon; danger?: boolean; onSelect: () => void };

/** Nút ba chấm mở danh sách thao tác. `popover` tự đóng bằng Esc hoặc khi bấm ra ngoài. */
export function ActionMenu({ label, actions, className }: { label: string; actions: MenuAction[]; className?: string }) {
  const id = useId();
  const menu = useRef<HTMLDivElement>(null);
  return (
    <>
      <button type="button" popoverTarget={id} aria-label={label} className={cn(buttonVariants({ variant: "ghost" }), "size-11 px-0", className)}>
        <EllipsisVertical aria-hidden size={20} strokeWidth={1.5} />
      </button>
      <div
        ref={menu}
        id={id}
        popover="auto"
        className={popoverClass("end", "min-w-48 p-1")}
      >
        <ul>
          {actions.map(({ label: text, icon: Icon, danger, onSelect }) => (
            <li key={text}>
              <Button
                variant="ghost"
                onClick={() => {
                  // Đóng trước để focus về nút ba chấm; dialog mở ra sau đó sẽ trả focus về đúng chỗ
                  menu.current?.hidePopover();
                  onSelect();
                }}
                className={cn("h-11 w-full justify-start px-3 font-normal", danger && "text-expense")}
              >
                <Icon aria-hidden size={20} strokeWidth={1.5} />
                {text}
              </Button>
            </li>
          ))}
        </ul>
      </div>
    </>
  );
}
