"use client";

import { useEffect } from "react";
import { Button } from "@/components/ui/button";
import { vi } from "@/messages/vi";
import { MessagePage } from "./message-page";

/** Nội dung của các file `error.tsx`: code giao diện bị lỗi, không phải lỗi gọi API (dùng `ErrorState`). */
export function CrashPage({ error, retry }: { error: unknown; retry: () => void }) {
  useEffect(() => console.error(error), [error]);
  return <MessagePage title={vi.errors.crashTitle} description={vi.errors.crash} action={<Button onClick={retry}>{vi.common.retry}</Button>} />;
}
