import { NextResponse, type NextRequest } from "next/server";

const CLIENT_IP_HEADER = "X-Finora-Client-IP";
const PROXY_SECRET_HEADER = "X-Finora-Proxy-Secret";

/**
 * Gắn IP người dùng và khoá bí mật vào request chuyển tới backend (ARCHITECTURE.md §5.1). Luôn ghi đè để
 * người dùng không tự đặt được hai header này. Chỉ sửa header của request, không bao giờ của response.
 */
export function proxy(request: NextRequest) {
  const headers = new Headers(request.headers);
  headers.delete(CLIENT_IP_HEADER);
  headers.delete(PROXY_SECRET_HEADER);

  // Vercel tự đặt x-real-ip nên không giả được; ở local chỉ có x-forwarded-for do Next.js đặt
  const clientIp = request.headers.get("x-real-ip") ?? request.headers.get("x-forwarded-for")?.split(",")[0].trim();
  const secret = process.env.PROXY_SHARED_SECRET;
  if (clientIp && secret) {
    headers.set(CLIENT_IP_HEADER, clientIp);
    headers.set(PROXY_SECRET_HEADER, secret);
  }
  return NextResponse.next({ request: { headers } });
}

export const config = { matcher: "/api/:path*" };
