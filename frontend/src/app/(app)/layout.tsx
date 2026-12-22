import { ThemeSync } from "@/components/common/theme-sync";
import { AppShell } from "@/components/layout/app-shell";

/** `proxy.ts` chặn người chưa đăng nhập; phiên hết hạn thì các lệnh gọi API trong AppShell phát hiện. */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  return (
    <>
      <ThemeSync />
      <AppShell>{children}</AppShell>
    </>
  );
}
