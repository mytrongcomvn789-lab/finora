import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  poweredByHeader: false,
  // Next.js dev mặc định chỉ nhận localhost; mở bằng 127.0.0.1 thì JavaScript không chạy và không đăng nhập được
  allowedDevOrigins: ["127.0.0.1"],
  turbopack: {
    rules: {
      "*.css": { loaders: ["@tailwindcss/turbopack"], as: "*.css" },
    },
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
