"use client";

import { X } from "lucide-react";
import { useId, useLayoutEffect, useRef } from "react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

type DialogProps = {
  title: string;
  description?: string;
  onClose: () => void;
  /** Đang gửi: chưa cho đóng, để không bỏ lỡ kết quả. */
  busy?: boolean;
  role?: "alertdialog";
  className?: string;
  children: React.ReactNode;
};

/**
 * Hộp thoại; trên điện thoại trượt lên từ cạnh dưới. Chỉ render khi cần mở. Bấm ra ngoài không đóng, để không mất
 * dữ liệu đang nhập. `<dialog>` của trình duyệt tự giữ focus bên trong và trả focus khi đóng.
 */
export function Dialog({ title, description, onClose, busy = false, role, className, children }: DialogProps) {
  const id = useId();
  const dialog = useRef<HTMLDialogElement>(null);
  useLayoutEffect(() => {
    const element = dialog.current;
    element?.showModal();
    return () => element?.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      role={role}
      aria-labelledby={`${id}-title`}
      aria-describedby={description ? `${id}-description` : undefined}
      onCancel={(event) => event.target === event.currentTarget && busy && event.preventDefault()}
      // Sự kiện đến muộn: bỏ qua nếu dialog đã mở lại (React Strict Mode) hoặc đã bị gỡ
      onClose={({ target, currentTarget }) => target === currentTarget && !currentTarget.open && currentTarget.isConnected && onClose()}
      className={cn(
        "m-auto mb-0 max-h-[90dvh] w-full max-w-none overflow-y-auto overscroll-contain rounded-t-2xl border bg-card text-foreground shadow-popover backdrop:bg-black/40",
        "sm:mb-auto sm:max-w-lg sm:rounded-2xl",
        className,
      )}
    >
      <div className="px-5 pt-5 sm:px-6 sm:pt-6">
        <div className="flex items-start justify-between gap-2">
          <h2 id={`${id}-title`} className="min-w-0 py-1.5 text-lg font-semibold wrap-break-word">{title}</h2>
          <Button variant="ghost" aria-label={vi.common.close} disabled={busy} onClick={onClose} className="-mt-1 -mr-2 size-11 px-0">
            <X aria-hidden size={20} strokeWidth={1.5} />
          </Button>
        </div>
        {description && <p id={`${id}-description`} className="mt-1 text-sm text-muted-foreground">{description}</p>}
        <div className="mt-4">{children}</div>
      </div>
    </dialog>
  );
}

/** Hàng nút ở cuối mọi dialog. Luôn thấy được khi nội dung dài phải cuộn; trên điện thoại các nút chia đều chiều ngang. */
export function DialogActions({ children }: { children: React.ReactNode }) {
  return (
    <div className="sticky bottom-0 -mx-5 flex justify-end gap-2 bg-card px-5 pt-2 pb-[calc(1.25rem+env(safe-area-inset-bottom))] max-sm:*:h-11 max-sm:*:flex-1 sm:-mx-6 sm:px-6 sm:pb-6">
      {children}
    </div>
  );
}
