// @vitest-environment node
import { NextRequest } from "next/server";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { proxy } from "./proxy";

/** Next.js truyền header đã sửa qua các header nội bộ x-middleware-request-*. */
const forwarded = (headers: Record<string, string>) => {
  const response = proxy(new NextRequest("http://localhost/api/v1/x", { headers }));
  return {
    ip: response.headers.get("x-middleware-request-x-finora-client-ip"),
    secret: response.headers.get("x-middleware-request-x-finora-proxy-secret"),
  };
};

beforeEach(() => void vi.stubEnv("PROXY_SHARED_SECRET", "bi-mat"));
afterEach(() => void vi.unstubAllEnvs());

it("ưu tiên IP do Vercel đặt", () =>
  expect(forwarded({ "x-real-ip": "203.0.113.5", "x-forwarded-for": "1.1.1.1" })).toEqual({ ip: "203.0.113.5", secret: "bi-mat" }));

it("ghi đè giá trị người dùng tự đặt", () =>
  expect(forwarded({ "x-real-ip": "203.0.113.5", "x-finora-client-ip": "9.9.9.9", "x-finora-proxy-secret": "doan" })).toEqual({
    ip: "203.0.113.5",
    secret: "bi-mat",
  }));

it("không biết IP hoặc thiếu khoá thì bỏ cả hai header", () => {
  expect(forwarded({ "x-finora-client-ip": "9.9.9.9" })).toEqual({ ip: null, secret: null });
  vi.stubEnv("PROXY_SHARED_SECRET", "");
  expect(forwarded({ "x-real-ip": "203.0.113.5" })).toEqual({ ip: null, secret: null });
});

const redirectOf = (path: string, cookie = "") =>
  proxy(new NextRequest(`http://localhost${path}`, { headers: { cookie } })).headers.get("location");

it("chưa đăng nhập thì chuyển về trang đăng nhập, nhớ trang đang mở", () => {
  expect(redirectOf("/wallets/7?tab=a")).toBe("http://localhost/login?next=%2Fwallets%2F7%3Ftab%3Da");
  expect(redirectOf("/dashboard", "FINORA_SESSION=x")).toBeNull();
});

it("trang công khai không bị chặn, kể cả khi còn cookie cũ", () => {
  for (const path of ["/", "/login", "/register", "/khong-co"]) {
    expect(redirectOf(path), path).toBeNull();
    expect(redirectOf(path, "FINORA_SESSION=x"), path).toBeNull();
  }
});
