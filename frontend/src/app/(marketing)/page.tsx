import { ThemeToggle } from "@/components/common/theme-toggle";
import { vi } from "@/messages/vi";

/** Trang tạm, thay bằng trang giới thiệu ở G2-11. */
export default function HomePage() {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center gap-6 bg-(image:--page-gradient) px-4 text-center">
      <p className="text-sm font-medium text-accent-text">{vi.home.eyebrow}</p>
      <h1 className="text-5xl font-semibold tracking-tight md:text-6xl">{vi.app.name}</h1>
      <p className="max-w-md text-muted-foreground">{vi.app.description}</p>
      <ThemeToggle />
    </main>
  );
}
