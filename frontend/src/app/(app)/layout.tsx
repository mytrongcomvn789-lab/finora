import { AppShell } from "@/components/layout/app-shell";

/** `proxy.ts` chặn người chưa đăng nhập; phiên hết hạn thì `/auth/me` trong AccountPanel phát hiện. */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  return <AppShell>{children}</AppShell>;
}
