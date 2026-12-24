import { randomUUID } from "node:crypto";
import { call, expect, noOverflow, signUp, test } from "./support";

test("mọi trang có header bảo mật, API dùng header của backend", async ({ request }) => {
  for (const path of ["/", "/login", "/reset-password", "/khong-ton-tai", "/icon.svg"]) {
    const headers = (await request.get(path)).headers();
    expect(headers, path).toMatchObject({
      "x-frame-options": "DENY",
      "x-content-type-options": "nosniff",
      "referrer-policy": "same-origin",
      "cross-origin-opener-policy": "same-origin",
    });
    expect(headers["permissions-policy"], path).toContain("camera=()");
    for (const rule of ["default-src 'self'", "object-src 'none'", "base-uri 'self'", "form-action 'self'", "frame-ancestors 'none'"]) {
      expect(headers["content-security-policy"], path).toContain(rule);
    }
    expect(headers, path).not.toHaveProperty("x-powered-by");
  }
  const api = (await request.get("/api/v1/auth/csrf")).headers();
  expect(api).toMatchObject({ "x-frame-options": "DENY", "x-content-type-options": "nosniff" });
  expect(api["cache-control"]).toContain("no-store");
});

test("trình duyệt chặn gửi dữ liệu sang trang khác và chặn nhúng Finora", async ({ browser, baseURL }) => {
  // Không dùng `page` có sẵn, vì nó coi mọi lần bị chặn là lỗi
  const context = await browser.newContext();
  const page = await context.newPage();
  await page.goto(`${baseURL}/login`);
  const blocked = await page.evaluate(async () => {
    const rules: string[] = [];
    document.addEventListener("securitypolicyviolation", (event) => rules.push(event.effectiveDirective));
    await fetch("https://example.com/?du-lieu=1").catch(() => {});
    const script = document.createElement("script");
    script.src = "https://example.com/x.js";
    document.head.append(script);
    const image = document.createElement("img");
    image.src = "https://example.com/x.png?du-lieu=1";
    document.body.append(image);
    await new Promise((resolve) => setTimeout(resolve, 500));
    return rules.sort();
  });
  expect(blocked).toEqual(["connect-src", "img-src", "script-src-elem"]);

  // Trang khác nhúng Finora vào khung để lừa bấm thì khung không hiện nội dung
  const other = await context.newPage();
  await other.route("https://lua-dao.example/", (route) =>
    route.fulfill({ contentType: "text/html", body: `<iframe src="${baseURL}/login"></iframe>` }),
  );
  await other.goto("https://lua-dao.example/");
  await expect.poll(() => other.frames()[1]?.url()).toBe("chrome-error://chromewebdata/");
  await context.close();
});

/** Kiểu nhập liệu hay dùng để chèn mã; phải hiện ra đúng như chữ đã gõ. */
const EVIL = `<img src=x onerror=window.hacked=1>`;

test("mã HTML nhập vào tên, ghi chú chỉ hiện như chữ", async ({ page }) => {
  test.setTimeout(120_000);
  await signUp(page);
  await call(page, "PUT", "/users/me", { fullName: EVIL });
  const wallet = await call<{ id: number }>(page, "POST", "/wallets", { name: EVIL, type: "CASH", description: EVIL, initialBalance: "9000000" });
  const category = await call<{ id: number }>(page, "POST", "/categories", {
    name: EVIL,
    type: "EXPENSE",
    icon: "utensils",
    color: "#6366F1",
    description: EVIL,
  });
  const today = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }).format(new Date());
  const transaction = await call<{ id: number }>(page, "POST", "/transactions", {
    clientRequestId: randomUUID(),
    type: "EXPENSE",
    walletId: wallet.id,
    categoryId: category.id,
    amount: "900000",
    title: EVIL,
    note: EVIL,
    transactionDate: today,
  });
  const budget = await call<{ id: number }>(page, "POST", "/budgets", {
    name: EVIL,
    categoryId: category.id,
    amount: "1000000",
    period: "MONTHLY",
    startDate: `${today.slice(0, 7)}-01`,
  });
  const goal = await call<{ id: number }>(page, "POST", "/savings-goals", {
    name: EVIL,
    description: EVIL,
    targetAmount: "1000000",
    startDate: today,
  });
  const rule = await call<{ id: number }>(page, "POST", "/recurring-transactions", {
    name: EVIL,
    type: "EXPENSE",
    amount: "50000",
    walletId: wallet.id,
    categoryId: category.id,
    note: EVIL,
    frequency: "MONTHLY",
    mode: "CONFIRM",
    startDate: today,
  });
  // Khoản chi thứ hai làm ngân sách vượt mức, để thông báo cũng chứa tên này
  await call(page, "POST", "/transactions", {
    clientRequestId: randomUUID(),
    type: "EXPENSE",
    walletId: wallet.id,
    categoryId: category.id,
    amount: "200000",
    title: EVIL,
    transactionDate: today,
  });

  for (const path of [
    "/dashboard",
    "/wallets",
    `/wallets/${wallet.id}`,
    "/categories",
    "/transactions",
    `/transactions/${transaction.id}/edit`,
    "/budgets",
    `/budgets/${budget.id}`,
    "/goals",
    `/goals/${goal.id}`,
    "/recurring",
    `/recurring/${rule.id}`,
    "/reports",
    "/reports?tab=category",
    "/notifications",
    "/settings",
    "/profile",
  ]) {
    await page.goto(path);
    await expect(page.getByRole("main").getByRole("heading", { level: 1 }), path).toBeVisible();
    await expect(page.locator("[aria-busy=true]"), path).toHaveCount(0);
    expect(await page.locator("img[src=x]").count(), path).toBe(0);
    expect(await page.evaluate(() => "hacked" in window), path).toBe(false);
    if (!path.startsWith("/reports") && path !== "/settings" && path !== "/profile") {
      await expect(page.getByRole("main").getByText(EVIL).filter({ visible: true }).first(), path).toBeVisible();
    }
    await noOverflow(page);
  }
});
