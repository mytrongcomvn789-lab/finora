import type { Page } from "@playwright/test";
import { expect, noOverflow, signUp, test } from "./support";

const main = (page: Page) => page.getByRole("main");
const row = (page: Page, text: string) => main(page).getByRole("row").filter({ hasText: text });
const card = (page: Page, name: string) => main(page).getByRole("region", { name, exact: true });
const save = (page: Page) => page.getByRole("button", { name: "Lưu", exact: true }).click();

async function addTransaction(page: Page, kind: "Chi" | "Thu", amount: string, category: string, title: string) {
  await page.goto("/transactions/new");
  await page.getByText(kind, { exact: true }).click();
  await page.getByLabel("Số tiền").fill(amount);
  await page.getByText(category, { exact: true }).click();
  await page.getByLabel("Tên (không bắt buộc)").fill(title);
  await noOverflow(page);
  await save(page);
  await expect(row(page, title)).toBeVisible();
}

/** T-UI-3 và T-UI-2: chỉ dùng giao diện, chạy ở 375, 768 và 1280px. */
test("đăng ký → ví → giao dịch → xoá, hoàn tác → tổng quan → báo cáo", async ({ page }) => {
  test.setTimeout(120_000);
  await signUp(page);
  await noOverflow(page);

  await page.goto("/wallets");
  await page.getByRole("button", { name: "Thêm ví" }).click();
  await page.getByLabel("Tên ví").fill("Tiền mặt");
  await page.getByLabel("Số dư đầu kỳ").fill("1000000");
  await save(page);
  await expect(page.getByRole("link", { name: /Tiền mặt/ })).toContainText("1.000.000 ₫");
  await noOverflow(page);

  await addTransaction(page, "Thu", "18000000", "Lương", "Lương tháng này");
  await addTransaction(page, "Chi", "85000", "Ăn uống", "Phở bò");
  await addTransaction(page, "Chi", "300000", "Mua sắm", "Áo khoác");
  await noOverflow(page);

  // Dùng phím vì trên điện thoại, toast vừa hiện có thể che nút vài giây
  await page.getByRole("button", { name: "Thao tác với Áo khoác" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await expect(row(page, "Áo khoác")).toHaveCount(0);
  await page.getByRole("button", { name: "Hoàn tác" }).click();
  await expect(row(page, "Áo khoác")).toBeVisible();

  await page.goto("/dashboard");
  await expect(card(page, "Tổng số dư")).toContainText("18.615.000 ₫");
  await expect(card(page, "Tổng thu nhập")).toContainText("18.000.000 ₫");
  await expect(card(page, "Tổng chi tiêu")).toContainText("385.000 ₫");
  await expect(card(page, "Giao dịch gần đây")).toContainText("Áo khoác");
  await noOverflow(page);

  await page.goto("/reports");
  await expect(main(page).getByRole("region", { name: /^Chi tiết theo/ }).getByRole("row").last()).toHaveText(
    "Tổng18.000.000 ₫385.000 ₫17.615.000 ₫",
  );
  await noOverflow(page);

  await page.goto("/wallets");
  await page.getByRole("link", { name: /Tiền mặt/ }).click();
  await expect(row(page, "Phở bò")).toContainText("−85.000 ₫");
  for (const path of ["/budgets", "/goals", "/recurring", "/categories", "/notifications", "/settings", "/profile"]) {
    await noOverflow(page);
    await page.goto(path);
    await expect(main(page).getByRole("heading", { level: 1 })).toBeAttached();
  }
  await noOverflow(page);
});
