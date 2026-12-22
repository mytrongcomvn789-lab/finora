import { NextResponse, type NextRequest } from "next/server";
import { isPrivatePath } from "@/lib/private-paths";

const SESSION_COOKIE = "FINORA_SESSION";
const CLIENT_IP_HEADER = "X-Finora-Client-IP";
const PROXY_SECRET_HEADER = "X-Finora-Proxy-Secret";

export function proxy(request: NextRequest) {
  return request.nextUrl.pathname.startsWith("/api/") ? forwardToBackend(request) : requireLogin(request);
}

/**
 * Chỉ xem có cookie hay không để chuyển hướng sớm; cookie còn hợp lệ hay không do backend quyết định
 * (ARCHITECTURE.md §3). Vì vậy không chuyển người có cookie khỏi `/login`: cookie hết hạn sẽ gây lặp vô hạn.
 */
function requireLogin({ nextUrl, cookies }: NextRequest) {
  if (cookies.has(SESSION_COOKIE) || !isPrivatePath(nextUrl.pathname)) return NextResponse.next();
  const login = new URL("/login", nextUrl);
  login.searchParams.set("next", nextUrl.pathname + nextUrl.search);
  return NextResponse.redirect(login);
}

/**
 * Gắn IP người dùng và khoá bí mật vào request chuyển tới backend (ARCHITECTURE.md §5.1). Luôn ghi đè để
 * người dùng không tự đặt được hai header này. Chỉ sửa header của request, không bao giờ của response.
 */
function forwardToBackend(request: NextRequest) {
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

// Bỏ qua file tĩnh: mọi đường dẫn trang đều không có dấu chấm
export const config = { matcher: ["/api/:path*", "/((?!_next/|.*\\.).*)"] };
