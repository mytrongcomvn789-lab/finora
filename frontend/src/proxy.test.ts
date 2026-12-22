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
