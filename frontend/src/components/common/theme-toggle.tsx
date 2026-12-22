"use client";

import { Monitor, Moon, Sun } from "lucide-react";
import { useTheme } from "next-themes";
import { useHydrated } from "@/lib/use-hydrated";
import { vi } from "@/messages/vi";
import { SegmentedControl } from "./segmented-control";

export const THEME_OPTIONS = [
  { value: "light", label: vi.theme.light, icon: Sun },
  { value: "dark", label: vi.theme.dark, icon: Moon },
  { value: "system", label: vi.theme.system, icon: Monitor },
] as const;

type Theme = (typeof THEME_OPTIONS)[number]["value"];

/** Chỉ đổi trên trình duyệt này, dùng ở trang công khai. Trong app, trang Cài đặt lưu theo tài khoản. */
export function ThemeToggle() {
  const { theme, setTheme } = useTheme();
  // Server không biết lựa chọn đã lưu, nên chỉ đánh dấu mục đang chọn sau khi chạy ở trình duyệt
  const hydrated = useHydrated();
  return <SegmentedControl label={vi.theme.label} options={THEME_OPTIONS} value={hydrated ? (theme as Theme) : undefined} onChange={setTheme} />;
}
