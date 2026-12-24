import { vi } from "@/messages/vi";
import { LoadingStatus } from "@/components/common/connection-status";
import { BottomNav } from "./bottom-nav";
import { Sidebar } from "./sidebar";
import { Topbar } from "./topbar";

export function AppShell({ children }: { children: React.ReactNode }) {
  return (
    <>
      <a
        href="#main"
        className="sr-only z-20 rounded-lg bg-foreground px-4 py-2 text-sm font-medium text-foreground-inverse focus:not-sr-only focus:fixed focus:top-3 focus:left-3"
      >
        {vi.nav.skipToContent}
      </a>
      <Sidebar />
      <div className="lg:pl-60">
        <Topbar />
        <main
          id="main"
          tabIndex={-1}
          className="mx-auto max-w-7xl px-4 pt-6 pb-[calc(5.5rem+env(safe-area-inset-bottom))] outline-none md:px-8 md:pt-8 lg:pb-8"
        >
          {children}
        </main>
      </div>
      <BottomNav />
      <LoadingStatus />
    </>
  );
}
