import { randomUUID } from "node:crypto";
import AxeBuilder from "@axe-core/playwright";
import type { Page } from "@playwright/test";
import { call, expect, noOverflow, signUp, test } from "./support";

type Id = { id: number };

/** Quét trang đang mở bằng axe (WCAG 2.2 AA) ở cả giao diện sáng và tối. */
async function expectAccessible(page: Page, name = page.url()) {
  for (const colorScheme of ["light", "dark"] as const) {
    await page.emulateMedia({ colorScheme, reducedMotion: "reduce" });
    await expect(page.locator("html")).toHaveClass(new RegExp(`\\b${colorScheme}\\b`));
    const { violations } = await new AxeBuilder({ page })
      .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa", "best-practice"])
      // Ô nằm nửa dưới thanh nút dính của hộp thoại, cuộn xuống là đủ to
      .disableRules("target-size")
      .analyze();
    const found = violations.flatMap(({ id, nodes }) => nodes.map(({ target, failureSummary }) => `${id}: ${target.join(" ")}\n${failureSummary}`));
    expect.soft(found, `${name}, ${colorScheme}`).toEqual([]);
  }
}

async function open(page: Page, path: string) {
  await page.goto(path);
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  await expect(page.locator(".animate-pulse")).toHaveCount(0);
}

/** Mỗi trang có đủ loại nội dung: ví âm, ngân sách vượt và gần hết, kỳ chờ xác nhận, thông báo. */
async function seed(page: Page) {
  const today = new Date(Date.now() + 7 * 3600_000).toISOString().slice(0, 10);
  const firstDay = `${today.slice(0, 8)}01`;
  const wallet = await call<Id>(page, "POST", "/wallets", { name: "Tiền mặt", type: "CASH", initialBalance: "1000000" });
  await call(page, "POST", "/wallets", { name: "Ngân hàng", type: "BANK", initialBalance: "-50000" });
  const categories = await call<(Id & { type: string })[]>(page, "GET", "/categories");
  const [food, transport] = categories.filter(({ type }) => type === "EXPENSE");
  const income = categories.find(({ type }) => type === "INCOME");
  const record = (type: string, categoryId: number | undefined, amount: string) =>
    call<Id>(page, "POST", "/transactions", { clientRequestId: randomUUID(), type, walletId: wallet.id, categoryId, amount, transactionDate: today });
  const { id: transaction } = await record("EXPENSE", food.id, "85000");
  await record("EXPENSE", transport.id, "30000");
  await record("INCOME", income?.id, "9000000");
  const addBudget = (name: string, categoryId: number, amount: string) =>
    call<Id>(page, "POST", "/budgets", { name, categoryId, amount, period: "MONTHLY", startDate: firstDay, endDate: null });
  const budget = await addBudget("Ăn uống", food.id, "50000");
  await addBudget("Đi lại", transport.id, "34000");
  const goal = await call<Id>(page, "POST", "/savings-goals", { name: "Mua laptop", targetAmount: "5000000", startDate: today, targetDate: null, walletId: null });
  await call(page, "POST", `/savings-goals/${goal.id}/contributions`, { clientRequestId: randomUUID(), sourceWalletId: wallet.id, amount: "500000", contributionDate: today });
  const rule = await call<Id>(page, "POST", "/recurring-transactions", {
    name: "Tiền điện", type: "EXPENSE", amount: "450000", walletId: wallet.id, toWalletId: null, categoryId: food.id, note: null,
    frequency: "MONTHLY", mode: "CONFIRM", startDate: today, endDate: null,
  });
  // Bộ lập lịch của test chạy 3 giây một lần, tạo kỳ chờ xác nhận kèm thông báo
  await expect.poll(async () => (await call<{ totalElements: number }>(page, "GET", "/notifications")).totalElements, { timeout: 20_000 }).toBeGreaterThan(0);
  return { wallet: wallet.id, transaction, budget: budget.id, goal: goal.id, rule: rule.id };
}

test("trang công khai và trang không tìm thấy", async ({ page }) => {
  for (const path of ["/", "/login", "/register", "/forgot-password", "/reset-password", "/reset-password?token=abc", "/khong-co-trang-nay"]) {
    await open(page, path);
    await noOverflow(page);
    await expectAccessible(page);
  }
  await expect(page).toHaveTitle("Không tìm thấy trang · Finora");
  await expect(page.getByRole("link", { name: "Về trang Tổng quan" })).toBeVisible();
});

test("mọi trang trong ứng dụng", async ({ page }) => {
  test.setTimeout(180_000);
  await signUp(page);
  const id = await seed(page);
  for (const path of [
    "/dashboard", "/transactions", "/transactions/new", `/transactions/${id.transaction}/edit`, "/wallets", `/wallets/${id.wallet}`, "/categories",
    "/budgets", `/budgets/${id.budget}`, "/goals", `/goals/${id.goal}`, "/recurring", `/recurring/${id.rule}`,
    "/reports", "/reports?tab=category", "/reports?tab=cash-flow", "/reports?tab=wallet", "/notifications", "/profile", "/settings",
  ]) {
    await open(page, path);
    await noOverflow(page);
    await expectAccessible(page);
  }
});

test("hộp thoại dùng được bằng bàn phím", async ({ page }) => {
  await signUp(page);
  await call(page, "POST", "/wallets", { name: "Tiền mặt", type: "CASH", initialBalance: "1000000" });
  for (const [path, name] of [["/wallets", "Thêm ví"], ["/categories", "Thêm danh mục"], ["/budgets", "Thêm ngân sách"], ["/goals", "Thêm mục tiêu"], ["/recurring", "Thêm định kỳ"]]) {
    await open(page, path);
    const trigger = page.getByRole("button", { name }).first();
    await trigger.press("Enter");
    const dialog = page.getByRole("dialog");
    await expect(dialog).toBeVisible();
    // Gửi form trống: con trỏ nhảy tới ô sai đầu tiên, ô đó gắn với thông báo lỗi
    await dialog.getByRole("button", { name: "Lưu", exact: true }).press("Enter");
    const invalid = dialog.locator(":focus");
    await expect(invalid).toHaveAttribute("aria-invalid", "true");
    await expect(invalid).toHaveAccessibleDescription(/\S/);
    await expectAccessible(page, name);
    await page.keyboard.press("Escape");
    await expect(dialog).toBeHidden();
    await expect(trigger).toBeFocused();
  }
});

test("mất mạng thì báo, có mạng lại thì tự tải tiếp", async ({ page, context }) => {
  await signUp(page);
  await open(page, "/dashboard");
  await context.setOffline(true);
  const banner = page.getByText("Mất kết nối mạng, đang chờ kết nối lại");
  await expect(banner).toBeVisible();
  await expectAccessible(page, "mất mạng");
  await context.setOffline(false);
  await expect(banner).toBeHidden();
});

test("máy chủ lỗi thì thử lại được; giao diện hỏng thì vẫn còn thanh điều hướng", async ({ page }) => {
  await signUp(page);
  let mode: "error" | "broken" | "ok" = "error";
  await page.route(/\/api\/v1\/wallets(\?|$)/, (route) => {
    if (mode === "error") return route.fulfill({ status: 500, json: { code: "INTERNAL_ERROR", title: "Hệ thống gặp lỗi, vui lòng thử lại sau" } });
    if (mode === "broken") return route.fulfill({ json: [null] });
    return route.continue();
  });
  await page.goto("/wallets");
  const main = page.getByRole("main");
  await expect(main.getByRole("alert")).toContainText("Hệ thống gặp lỗi");
  mode = "ok";
  await main.getByRole("button", { name: "Thử lại" }).click();
  await expect(main.getByText("Chưa có ví nào")).toBeVisible();

  mode = "broken";
  await page.goto("/wallets");
  await expect(main.getByRole("heading", { name: "Trang gặp sự cố" })).toBeVisible();
  await expect(page.getByRole("navigation", { name: "Điều hướng chính" })).toBeVisible();
  await expect(main.getByRole("button", { name: "Thử lại" })).toBeVisible();
});
