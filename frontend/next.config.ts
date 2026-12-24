import type { NextConfig } from "next";

const dev = process.env.NODE_ENV === "development";

/**
 * Trang chỉ tải và gửi dữ liệu trong chính domain của Finora. Script viết thẳng trong HTML vẫn được phép: muốn
 * chặn thì mọi trang phải dựng lại ở mỗi lần mở (ARCHITECTURE.md §5.7).
 */
const contentSecurityPolicy = [
  "default-src 'self'",
  // Next.js dev dùng eval và WebSocket để tự cập nhật khi sửa code
  `script-src 'self' 'unsafe-inline'${dev ? " 'unsafe-eval'" : ""}`,
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' data: blob:",
  `connect-src 'self'${dev ? " ws:" : ""}`,
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
  "frame-ancestors 'none'",
].join("; ");

const securityHeaders = [
  { key: "Content-Security-Policy", value: contentSecurityPolicy },
  { key: "X-Frame-Options", value: "DENY" },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "Referrer-Policy", value: "same-origin" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=(), payment=(), usb=()" },
  { key: "Cross-Origin-Opener-Policy", value: "same-origin" },
];

const nextConfig: NextConfig = {
  poweredByHeader: false,
  // Next.js dev mặc định chỉ nhận localhost; mở bằng 127.0.0.1 thì JavaScript không chạy và không đăng nhập được
  allowedDevOrigins: ["127.0.0.1"],
  turbopack: {
    rules: {
      "*.css": { loaders: ["@tailwindcss/turbopack"], as: "*.css" },
    },
  },
  // Trừ /api: Spring Security tự đặt header cho response của nó
  async headers() {
    return [{ source: "/((?!api/).*)", headers: securityHeaders }];
  },
  // Trình duyệt chỉ thấy một domain nên cookie session dùng được mà không cần CORS (ARCHITECTURE.md §5.1)
  async rewrites() {
    const backendUrl = process.env.BACKEND_URL;
    if (!backendUrl) throw new Error("Thiếu BACKEND_URL (local: tạo .env ở gốc repo từ .env.example)");
    if (!process.env.PROXY_SHARED_SECRET) throw new Error("Thiếu PROXY_SHARED_SECRET (phải trùng với backend)");
    return [{ source: "/api/:path*", destination: `${backendUrl}/api/:path*` }];
  },
};

export default nextConfig;
