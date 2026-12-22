import type { Metadata, Viewport } from "next";
import { Be_Vietnam_Pro } from "next/font/google";
import { Providers } from "@/components/common/providers";
import { vi } from "@/messages/vi";
import "./globals.css";

const beVietnamPro = Be_Vietnam_Pro({
  subsets: ["vietnamese", "latin"],
  weight: ["300", "400", "500", "600"],
  variable: "--font-be-vietnam-pro",
});

export const metadata: Metadata = {
  title: { default: vi.app.name, template: `%s · ${vi.app.name}` },
  description: vi.app.description,
};

// Cho nội dung tràn tới mép màn hình có tai thỏ, để env(safe-area-inset-*) có giá trị
export const viewport: Viewport = { viewportFit: "cover" };

export default function RootLayout({ children }: { children: React.ReactNode }) {
  // suppressHydrationWarning: next-themes gắn class sáng/tối trước khi React chạy
  return (
    <html lang="vi" className={beVietnamPro.variable} suppressHydrationWarning>
      <body className="min-h-dvh font-sans antialiased">
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
