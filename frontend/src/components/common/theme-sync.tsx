"use client";

import { useTheme } from "next-themes";
import { useEffect } from "react";
import { useSettings } from "@/features/settings/queries";

/** Áp dụng giao diện đã lưu trong tài khoản, nên đăng nhập ở máy khác vẫn thấy đúng lựa chọn của mình. */
export function ThemeSync() {
  const { setTheme } = useTheme();
  const theme = useSettings().data?.theme;
  useEffect(() => {
    if (theme) setTheme(theme.toLowerCase());
  }, [theme, setTheme]);
  return null;
}
