"use client";

import { onlineManager, useIsFetching } from "@tanstack/react-query";
import { WifiOff } from "lucide-react";
import { useSyncExternalStore } from "react";
import { vi } from "@/messages/vi";

/**
 * Mất mạng thì TanStack Query tạm dừng mọi request và tự gửi tiếp khi có mạng, nên phải nói rõ vì sao trang đang chờ.
 * Vùng `status` luôn có mặt để trình đọc màn hình đọc được chữ vừa thêm vào.
 */
export function OfflineBanner() {
  const online = useSyncExternalStore((notify) => onlineManager.subscribe(notify), () => onlineManager.isOnline(), () => true);
  return (
    <div role="status" className="sticky top-0 z-20">
      {!online && (
        <p data-offline className="flex h-7 items-center justify-center gap-2 bg-warning-soft px-4 text-xs font-medium text-warning">
          <WifiOff aria-hidden size={16} strokeWidth={1.5} />
          {vi.common.offline}
        </p>
      )}
    </div>
  );
}

/** Khối giữ chỗ khi tải không có chữ, nên báo riêng cho trình đọc màn hình. Bỏ qua các lần làm mới ngầm. */
export function LoadingStatus() {
  const loading = useIsFetching({ predicate: ({ state }) => state.status === "pending" }) > 0;
  return <p role="status" className="sr-only">{loading && vi.common.loading}</p>;
}
