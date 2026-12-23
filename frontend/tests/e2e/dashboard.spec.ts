import type { Page } from "@playwright/test";
import { addDays, dateRanges, formatDate, todayInVietnam } from "../../src/lib/date";
import { expect, signUp, test } from "./support";

const kpi = (page: Page, name: string) => page.getByRole("main").getByRole("region", { name, exact: true });
const today = todayInVietnam();
const lastMonth = dateRanges(today).lastMonth.to;

/** Tạo dữ liệu bằng API cho nhanh; form đã có test riêng. */
async function call<T>(page: Page, method: string, path: string, data?: object): Promise<T> {
  if (!(await page.context().cookies()).some(({ name }) => name === "XSRF-TOKEN")) await page.request.get("/api/v1/auth/csrf");
  const token = (await page.context().cookies()).find(({ name }) => name === "XSRF-TOKEN")?.value ?? "";
  const response = await page.request.fetch(`/api/v1${path}`, { method, data, headers: { "X-XSRF-TOKEN": token } });
  expect(response.ok(), `${method} ${path}: ${await response.text()}`).toBe(true);
  return response.json();
}

test("số liệu, biểu đồ và bộ lọc theo giao dịch thật", async ({ page }) => {
  await signUp(page);
  await expect(page.getByText("Chào mừng bạn đến với Finora")).toBeVisible();

  const wallet = (name: string, initialBalance: string) =>
    call<{ id: number }>(page, "POST", "/wallets", { name, type: "CASH", initialBalance, description: "" });
  const main = await wallet("Ví chính", "1000000");
  const cash = await wallet("Tiền lẻ", "50000");
  const categories = await call<{ id: number; name: string }[] | { items: { id: number; name: string }[] }>(page, "GET", "/categories?status=ALL");
  const idOf = (name: string) => (Array.isArray(categories) ? categories : categories.items).find((item) => item.name === name)?.id;
  const add = (type: string, amount: string, transactionDate: string, extra: object) =>
    call(page, "POST", "/transactions", { type, amount, transactionDate, walletId: main.id, toWalletId: null, categoryId: null, title: "", note: "", clientRequestId: crypto.randomUUID(), ...extra });
  await add("INCOME", "18000000", today, { categoryId: idOf("Lương") });
  await add("EXPENSE", "3000000", today, { categoryId: idOf("Ăn uống"), title: "Đi chợ" });
  await add("EXPENSE", "1000000", today, { categoryId: idOf("Di chuyển") });
  await add("EXPENSE", "700000", lastMonth, { categoryId: idOf("Mua sắm") });
  await add("TRANSFER", "200000", today, { walletId: cash.id, toWalletId: main.id });

  await page.goto("/dashboard");
  await expect(kpi(page, "Tổng số dư")).toContainText("14.350.000 ₫");
  await expect(kpi(page, "Tổng thu nhập")).toContainText("18.000.000 ₫");
  await expect(kpi(page, "Tổng chi tiêu")).toContainText("4.000.000 ₫");
  await expect(kpi(page, "Dòng tiền ròng")).toContainText("+14.000.000 ₫");
  await expect(kpi(page, "Có ví đang âm").getByRole("link")).toContainText("−150.000 ₫");

  // Bảng số liệu của biểu đồ có đúng ngày và số tiền
  const flow = kpi(page, "Thu và chi theo thời gian").first();
  await expect(flow.locator(".recharts-bar-rectangle path").first()).toBeVisible();
  await flow.getByText("Xem bảng số liệu").click();
  await expect(flow.getByRole("row", { name: new RegExp(formatDate(today)) })).toContainText("4.000.000 ₫");
  const byCategory = kpi(page, "Chi theo danh mục");
  await expect(byCategory.locator(".recharts-pie-sector")).toHaveCount(2);
  await expect(byCategory.getByRole("link").first()).toContainText("75%");
  await expect(kpi(page, "Giao dịch gần đây").getByRole("row")).toHaveCount(6);
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);

  await page.getByLabel("Thời gian", { exact: true }).selectOption("Tháng trước");
  await expect(page).toHaveURL(/range=LAST_MONTH/);
  await expect(kpi(page, "Tổng chi tiêu")).toContainText("700.000 ₫");
  await expect(kpi(page, "Tổng thu nhập")).toContainText("Tổng thu nhập0 ₫");
  await expect(kpi(page, "Tổng số dư")).toContainText("14.350.000 ₫");
  await page.reload();
  await expect(kpi(page, "Tổng chi tiêu")).toContainText("700.000 ₫");

  // Khoảng tự chọn trên liên kết
  await page.goto(`/dashboard?range=CUSTOM&from=${addDays(lastMonth, -1)}&to=${today}`);
  await expect(kpi(page, "Tổng chi tiêu")).toContainText("4.700.000 ₫");
  await expect(page.getByRole("button", { name: /^Từ ngày/ })).toBeVisible();

  // Bấm danh mục thì mở đúng các khoản chi của danh mục đó
  await kpi(page, "Chi theo danh mục").getByRole("link", { name: /Ăn uống/ }).click();
  await expect(page).toHaveURL(/\/transactions\?.*categoryId=/);
  await expect(page.getByRole("main").getByRole("row").filter({ hasText: "Đi chợ" })).toBeVisible();
  await expect(page.getByRole("main").getByRole("row")).toHaveCount(2);

  // Xoá trong trang tổng quan thì số liệu đổi theo
  await page.goto("/dashboard");
  await page.getByRole("button", { name: "Thao tác với Đi chợ" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await expect(kpi(page, "Tổng chi tiêu")).toContainText("1.000.000 ₫");
  await expect(kpi(page, "Tổng số dư")).toContainText("17.350.000 ₫");
});
