"use client";

import { useTheme } from "next-themes";
import { Toaster as Sonner } from "sonner";
import { vi } from "@/messages/vi";

/** Trên màn hình nhỏ, toast nằm phía trên thanh điều hướng dưới. */
export function Toaster() {
  const { resolvedTheme } = useTheme();
  return (
    <Sonner
      theme={resolvedTheme === "dark" ? "dark" : "light"}
      position="bottom-right"
      duration={4000}
      containerAriaLabel={vi.common.toasts}
      mobileOffset={{ bottom: "calc(5rem + env(safe-area-inset-bottom))" }}
      style={{
        fontFamily: "inherit",
        "--normal-bg": "var(--card)",
        "--normal-text": "var(--foreground)",
        "--normal-border": "var(--border)",
      } as React.CSSProperties}
    />
  );
}
