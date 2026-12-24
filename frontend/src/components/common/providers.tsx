"use client";

import { QueryClientProvider } from "@tanstack/react-query";
import { ThemeProvider } from "next-themes";
import { useState } from "react";
import { createQueryClient } from "@/lib/query-client";
import { OfflineBanner } from "./connection-status";
import { Toaster } from "./toaster";

export function Providers({ children }: { children: React.ReactNode }) {
  const [queryClient] = useState(createQueryClient);
  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider attribute="class" defaultTheme="system" enableSystem disableTransitionOnChange>
        <OfflineBanner />
        {children}
        <Toaster />
      </ThemeProvider>
    </QueryClientProvider>
  );
}
