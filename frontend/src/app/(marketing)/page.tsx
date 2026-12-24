import { ArrowLeftRight, ChartPie, PiggyBank, Wallet } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { ThemeToggle } from "@/components/common/theme-toggle";
import { DashboardPreview } from "@/components/landing/dashboard-preview";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.landing;
const FEATURES = [
  { icon: Wallet, title: vi.nav.wallets, description: text.wallets },
  { icon: ArrowLeftRight, title: vi.nav.transactions, description: text.transactions },
  { icon: ChartPie, title: vi.nav.budgets, description: text.budgets },
  { icon: PiggyBank, title: vi.nav.goals, description: text.goals },
];
const CONTAINER = "mx-auto w-full max-w-5xl px-4 md:px-8";

export const metadata: Metadata = { title: { absolute: text.pageTitle } };

export default function LandingPage() {
  return (
    <div className="flex min-h-dvh flex-col bg-(image:--page-gradient)">
      <header className={cn(CONTAINER, "flex items-center justify-between gap-2 py-4")}>
        <span className="text-lg font-semibold tracking-tight">{vi.app.name}</span>
        <nav aria-label={text.account} className="flex items-center gap-1 sm:gap-2">
          {/* Tới thẳng ứng dụng: chưa đăng nhập thì được chuyển sang trang đăng nhập, còn phiên thì vào luôn */}
          <Link href="/dashboard" prefetch={false} className={cn(buttonVariants({ variant: "ghost" }), "h-11 max-sm:px-3")}>{text.logIn}</Link>
          <Link href="/register" className={cn(buttonVariants({ variant: "accent" }), "h-11 rounded-full")}>{text.start}</Link>
        </nav>
      </header>
      <main className={cn(CONTAINER, "flex flex-1 flex-col gap-16 py-12 md:gap-24 md:py-20")}>
        <section className="flex flex-col items-center gap-6 text-center">
          <h1 className="max-w-3xl text-4xl font-semibold tracking-tight text-balance sm:text-5xl md:text-6xl">{text.headline}</h1>
          <p className="max-w-xl text-pretty text-muted-foreground md:text-lg">{text.intro}</p>
          <Link href="/register" className={cn(buttonVariants({ size: "lg" }), "rounded-full")}>{text.createAccount}</Link>
          <div className="mt-6 w-full md:mt-10"><DashboardPreview /></div>
        </section>
        <section aria-labelledby="features" className="flex flex-col gap-8">
          <h2 id="features" className="text-center text-2xl font-semibold tracking-tight text-balance md:text-3xl">{text.features}</h2>
          <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:gap-6">
            {FEATURES.map(({ icon: Icon, title, description }) => (
              <li key={title} className="rounded-2xl border bg-card p-6 shadow-card">
                <Icon aria-hidden size={24} strokeWidth={1.5} className="text-accent-text" />
                <h3 className="mt-4 font-medium">{title}</h3>
                <p className="mt-1 text-sm text-pretty text-muted-foreground">{description}</p>
              </li>
            ))}
          </ul>
          <p className="mx-auto max-w-xl text-center text-sm text-pretty text-muted-foreground">{text.manual}</p>
        </section>
      </main>
      <footer className="border-t">
        <div className={cn(CONTAINER, "flex flex-wrap items-center justify-between gap-4 py-4 text-sm text-muted-foreground")}>
          <p>{text.pageTitle}</p>
          <ThemeToggle />
        </div>
      </footer>
    </div>
  );
}
