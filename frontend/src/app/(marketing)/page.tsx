import Link from "next/link";
import { ThemeToggle } from "@/components/common/theme-toggle";
import { buttonVariants } from "@/components/ui/button";
import { WireframeBadge, WireframeBlock } from "@/components/wireframe/wireframe";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const FEATURES = [vi.nav.wallets, vi.nav.transactions, vi.nav.budgets, vi.nav.goals];

/** Bản phác, thay bằng trang giới thiệu thật ở G2-11. */
export default function HomePage() {
  return (
    <div className="flex min-h-dvh flex-col bg-(image:--page-gradient)">
      <header className="mx-auto flex w-full max-w-7xl items-center justify-between px-4 py-4 md:px-8">
        <span className="text-lg font-semibold tracking-tight">{vi.app.name}</span>
        <Link href="/login" className={cn(buttonVariants({ variant: "ghost" }), "h-11")}>Đăng nhập</Link>
      </header>
      <main className="mx-auto flex w-full max-w-7xl flex-1 flex-col items-center gap-6 px-4 py-12 text-center md:px-8">
        <WireframeBadge />
        <h1 className="text-5xl font-semibold tracking-tight md:text-6xl">{vi.app.name}</h1>
        <p className="max-w-md text-muted-foreground">{vi.app.description}</p>
        <Link href="/register" className={cn(buttonVariants({ variant: "accent", size: "lg" }), "rounded-full")}>Bắt đầu miễn phí</Link>
        <Link href="/dashboard" className={cn(buttonVariants({ variant: "link" }), "h-11")}>Xem bản phác trong app ›</Link>
        <div className="grid w-full grid-cols-1 gap-4 md:grid-cols-12 md:gap-6">
          <WireframeBlock label="Ảnh chụp giao diện Tổng quan" height="lg" />
          {FEATURES.map((label) => <WireframeBlock key={label} label={label} width="quarter" />)}
        </div>
        <ThemeToggle />
      </main>
    </div>
  );
}
