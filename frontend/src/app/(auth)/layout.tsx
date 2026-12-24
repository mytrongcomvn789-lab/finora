import Link from "next/link";
import { vi } from "@/messages/vi";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center gap-6 bg-(image:--page-gradient) px-4 py-8">
      <Link href="/" className="flex min-h-11 items-center text-xl font-semibold tracking-tight">{vi.app.name}</Link>
      <div className="w-full max-w-sm rounded-2xl border bg-card p-6 shadow-card">{children}</div>
    </main>
  );
}
