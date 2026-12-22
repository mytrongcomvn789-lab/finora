import { AppShell } from "@/components/layout/app-shell";

/** Kiểm tra đăng nhập (`/auth/me`) thêm ở giai đoạn 2. */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  return <AppShell>{children}</AppShell>;
}
