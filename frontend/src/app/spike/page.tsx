"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { api, ApiError } from "@/lib/api-client";

/** Trang thử phiên, CSRF và IP client (G1-8, G1-9). Xoá cùng package vn.finora.spike khi có đăng nhập thật. */
export default function SpikePage() {
  const [result, setResult] = useState("Chưa gọi");
  const [pending, setPending] = useState(false);

  const run = (action: () => Promise<unknown>) => async () => {
    setPending(true);
    try {
      setResult(JSON.stringify((await action()) ?? "Thành công", null, 2));
    } catch (error) {
      setResult(error instanceof ApiError ? `${error.status} ${error.code}: ${error.message}` : String(error));
    } finally {
      setPending(false);
    }
  };

  return (
    <main className="mx-auto flex max-w-xl flex-col gap-4 px-4 py-8">
      <h1 className="text-2xl font-semibold tracking-tight">Trang thử đăng nhập</h1>
      <p className="text-muted-foreground">Đăng nhập giả, chỉ để kiểm tra kỹ thuật.</p>
      <div className="flex flex-wrap gap-3">
        <Button loading={pending} onClick={run(() => api.post("/spike/login", { userId: 7 }))}>Đăng nhập</Button>
        <Button variant="secondary" loading={pending} onClick={run(() => api.get("/spike/me"))}>Xem phiên</Button>
        <Button variant="secondary" loading={pending} onClick={run(() => api.post("/auth/logout"))}>Đăng xuất</Button>
      </div>
      <pre role="status" className="overflow-x-auto rounded-2xl border bg-surface p-4 text-sm">{result}</pre>
    </main>
  );
}
