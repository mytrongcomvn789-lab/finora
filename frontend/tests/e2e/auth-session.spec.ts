import { randomUUID } from "node:crypto";
import { expect, type Page, test } from "@playwright/test";

const PASSWORD = "mat-khau-e2e-123";

type Result = { status: number; body: { code?: string; email?: string } | null };

/** Gọi API từ trong trang, để cookie và CSRF đi đúng đường của trình duyệt qua Next.js. */
function call(page: Page, method: string, path: string, body?: object, csrf?: string): Promise<Result> {
  return page.evaluate(
    async ({ method, path, body, csrf }) => {
      const readToken = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1];
      if (method !== "GET" && !readToken()) await fetch("/api/v1/auth/csrf");
      const response = await fetch(`/api/v1${path}`, {
        method,
        headers: {
          "Content-Type": "application/json",
          ...(method === "GET" ? {} : { "X-XSRF-TOKEN": csrf ?? decodeURIComponent(readToken() ?? "") }),
        },
        body: body && JSON.stringify(body),
      });
      const text = await response.text();
      return { status: response.status, body: text ? JSON.parse(text) : null };
    },
    { method, path, body, csrf },
  );
}

async function registerAndLogin(page: Page) {
  const email = `e2e-${randomUUID()}@example.com`;
  await page.goto("/");
  const registered = await call(page, "POST", "/auth/register", {
    fullName: "Người Dùng Thử",
    email,
    password: PASSWORD,
    confirmPassword: PASSWORD,
  });
  expect(registered.status).toBe(201);
  expect((await call(page, "POST", "/auth/login", { email, password: PASSWORD })).status).toBe(200);
  return email;
}

async function sessionCookie(page: Page) {
  return (await page.context().cookies()).find((cookie) => /session/i.test(cookie.name));
}

test("đăng nhập giữ sau khi tải lại và khi mở lại trình duyệt", async ({ page }) => {
  const email = await registerAndLogin(page);
  await page.reload();
  expect((await call(page, "GET", "/auth/me")).body?.email).toBe(email);

  const cookie = await sessionCookie(page);
  expect(cookie).toMatchObject({ httpOnly: true, sameSite: "Lax" });
  // -1 là cookie mất khi đóng trình duyệt
  expect(cookie!.expires).toBeGreaterThan(Date.now() / 1000 + 7 * 24 * 3600);
});

test("sai mật khẩu và sai mã CSRF đều bị từ chối", async ({ page }) => {
  const email = await registerAndLogin(page);
  const wrong = await call(page, "POST", "/auth/login", { email, password: "sai-mat-khau" });
  expect(wrong.status).toBe(401);
  const forged = await call(page, "POST", "/auth/logout", undefined, "ma-gia");
  expect(forged).toMatchObject({ status: 403, body: { code: "CSRF_INVALID" } });
  expect((await call(page, "GET", "/auth/me")).status).toBe(200);
});

test("đăng xuất huỷ phiên, dùng lại cookie cũ không vào được", async ({ page }) => {
  await registerAndLogin(page);
  const old = await sessionCookie(page);
  expect((await call(page, "POST", "/auth/logout")).status).toBe(204);
  expect((await call(page, "GET", "/auth/me")).status).toBe(401);
  await page.context().addCookies([old!]);
  expect((await call(page, "GET", "/auth/me")).status).toBe(401);
});

test("header nội bộ của proxy không lộ ra trình duyệt", async ({ page }) => {
  await registerAndLogin(page);
  const response = await page.request.get("/api/v1/auth/me", {
    headers: { "X-Finora-Client-IP": "203.0.113.99", "X-Finora-Proxy-Secret": "doan" },
  });
  expect(response.status()).toBe(200);
  expect(Object.keys(response.headers()).filter((name) => /finora|middleware/.test(name))).toEqual([]);
});
