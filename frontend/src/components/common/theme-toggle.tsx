"use client";

import { Monitor, Moon, Sun } from "lucide-react";
import { useTheme } from "next-themes";
import { useSyncExternalStore } from "react";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const OPTIONS = [
  { value: "light", label: vi.theme.light, icon: Sun },
  { value: "dark", label: vi.theme.dark, icon: Moon },
  { value: "system", label: vi.theme.system, icon: Monitor },
] as const;

const noSubscription = () => () => {};

export function ThemeToggle() {
  const { theme, setTheme } = useTheme();
  // Server không biết lựa chọn đã lưu, nên chỉ đánh dấu mục đang chọn sau khi chạy ở trình duyệt
  const isClient = useSyncExternalStore(noSubscription, () => true, () => false);

  return (
    <fieldset className="inline-flex rounded-full border bg-card p-1">
      <legend className="sr-only">{vi.theme.label}</legend>
      {OPTIONS.map(({ value, label, icon: Icon }) => (
        <label
          key={value}
          className={cn(
            "flex h-11 cursor-pointer items-center gap-2 rounded-full px-3 text-sm text-muted-foreground transition-colors duration-150",
            "hover:text-foreground has-checked:bg-accent-soft has-checked:text-accent-text",
            "has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ring",
          )}
        >
          <input
            type="radio"
            name="theme"
            value={value}
            checked={isClient && theme === value}
            onChange={() => setTheme(value)}
            className="sr-only"
          />
          <Icon aria-hidden size={16} strokeWidth={1.5} />
          {label}
        </label>
      ))}
    </fieldset>
  );
}
