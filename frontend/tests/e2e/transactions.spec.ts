import { randomUUID } from "node:crypto";
import type { Page } from "@playwright/test";
import { call, expect, signUp, test } from "./support";

const row = (page: Page, text: string) => page.getByRole("main").getByRole("row").filter({ hasText: text });
const save = (page: Page) => page.getByRole("button", { name: "Lưu", exact: true }).click();
const noOverflow = async (page: Page) =>
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
/** Dùng phím vì trên điện thoại, toast vừa hiện có thể che nút vài giây. */
async function choose(page: Page, name: string, action: string) {
  await page.getByRole("button", { name: `Thao tác với ${name}` }).press("Enter");
  await page.getByRole("button", { name: action, exact: true }).click();
}
async function addWallet(page: Page, name: string, balance: string) {
  await page.getByRole("button", { name: "Thêm ví" }).click();
  await page.getByLabel("Tên ví").fill(name);
  await page.getByLabel("Số dư đầu kỳ").fill(balance);
  await save(page);
  await expect(page.getByRole("dialog", { name: "Thêm ví" })).toBeHidden();
}
async function balanceOf(page: Page, name: string, balance: string) {
  await page.goto("/wallets");
  await expect(page.getByRole("link", { name: new RegExp(name) })).toContainText(balance);
}

test("thu, chi, chuyển tiền, sửa, xoá, hoàn tác và số dư luôn đúng", async ({ page }) => {
  await signUp(page);
  await page.goto("/transactions/new");
  await expect(page.getByText("Bạn chưa có ví nào")).toBeVisible();
  await page.goto("/wallets");
  await addWallet(page, "Ví chính", "1000000");
  await addWallet(page, "Ngân hàng", "5000000");

  // Đặt ví mặc định thì form chọn sẵn ví đó
  await page.goto("/settings");
  await page.getByLabel("Ví mặc định").selectOption({ label: "Ví chính · 1.000.000 ₫" });
  await expect(page.getByText("Đã lưu cài đặt")).toBeVisible();

  await page.getByRole("link", { name: "Thêm giao dịch" }).click();
  await expect(page.getByLabel("Ví", { exact: true })).toHaveValue(/\d+/);
  await page.getByLabel("Số tiền").pressSequentially("85000");
  await page.getByText("Ăn uống", { exact: true }).click();
  await page.getByLabel("Tên (không bắt buộc)").fill("Phở bò");
  await expect(page.getByRole("region", { name: "Số dư sau khi lưu" })).toContainText("915.000 ₫");
  await noOverflow(page);
  await save(page);
  await expect(page).toHaveURL(/\/transactions$/);
  await expect(row(page, "Phở bò")).toContainText("−85.000 ₫");
  await noOverflow(page);

  await page.goto("/transactions/new");
  await page.getByText("Thu", { exact: true }).click();
  await page.getByLabel("Số tiền").fill("2000000");
  await page.getByText("Lương", { exact: true }).click();
  await page.getByRole("button", { name: /^Ngày: Hôm nay/ }).click();
  // Mở lịch thì focus vào ngày đang chọn, đi tiếp được bằng phím mũi tên
  await expect(page.getByRole("dialog", { name: "Ngày" }).locator('[aria-pressed="true"]')).toBeFocused();
  await page.keyboard.press("ArrowLeft");
  await page.keyboard.press("Enter");
  await save(page);
  await expect(row(page, "Lương")).toContainText("+2.000.000 ₫");
  await expect(row(page, "Lương")).toContainText("Hôm qua");

  await page.goto("/transactions/new");
  await page.getByText("Chuyển tiền", { exact: true }).click();
  await page.getByLabel("Số tiền").fill("500000");
  await page.getByLabel("Đến ví").selectOption({ label: "Ngân hàng · 5.000.000 ₫" });
  await save(page);
  await expect(row(page, "Ví chính → Ngân hàng")).toContainText("500.000 ₫");
  await balanceOf(page, "Ví chính", "2.415.000 ₫");
  await balanceOf(page, "Ngân hàng", "5.500.000 ₫");

  // Sửa từ trang ví thì lưu xong quay lại trang ví
  await page.getByRole("link", { name: /Ví chính/ }).click();
  await expect(row(page, "Chuyển tới Ngân hàng")).toContainText("−500.000 ₫");
  await choose(page, "Phở bò", "Sửa");
  await page.getByLabel("Số tiền").fill("100000");
  await save(page);
  await expect(page).toHaveURL(/\/wallets\/\d+$/);
  await expect(row(page, "Phở bò")).toContainText("−100.000 ₫");
  await balanceOf(page, "Ví chính", "2.400.000 ₫");

  await page.goto("/transactions");
  await choose(page, "Phở bò", "Xoá");
  await expect(row(page, "Phở bò")).toHaveCount(0);
  await page.getByRole("button", { name: "Hoàn tác" }).click();
  await expect(row(page, "Phở bò")).toBeVisible();
  await balanceOf(page, "Ví chính", "2.400.000 ₫");
  await page.goto("/transactions");
  await choose(page, "Phở bò", "Xoá");
  await expect(row(page, "Phở bò")).toHaveCount(0);
  await balanceOf(page, "Ví chính", "2.500.000 ₫");
});

test("bộ lọc nằm trên thanh địa chỉ, giữ nguyên khi tải lại", async ({ page }) => {
  await signUp(page);
  await page.goto("/wallets");
  await addWallet(page, "Ví chính", "1000000");
  for (const [amount, category, name] of [["20000", "Ăn uống", "Bánh mì"], ["300000", "Mua sắm", "Áo khoác"]]) {
    await page.goto("/transactions/new");
    await page.getByLabel("Số tiền").fill(amount);
    await page.getByText(category, { exact: true }).click();
    await page.getByLabel("Tên (không bắt buộc)").fill(name);
    await save(page);
    await expect(row(page, name)).toBeVisible();
  }
  // Số dư đầu kỳ cũng nằm trong danh sách
  await expect(page.getByRole("main").getByRole("row")).toHaveCount(4);
  await page.getByRole("button", { name: "Chi", exact: true }).click();
  await expect(row(page, "Số dư đầu kỳ")).toHaveCount(0);
  await page.getByLabel("Tìm theo tên hoặc ghi chú").fill("bánh");
  await expect(row(page, "Áo khoác")).toHaveCount(0);
  await expect(row(page, "Bánh mì")).toBeVisible();
  await page.reload();
  await expect(page.getByRole("button", { name: "Chi", exact: true })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByLabel("Tìm theo tên hoặc ghi chú")).toHaveValue("bánh");
  await expect(row(page, "Áo khoác")).toHaveCount(0);

  await page.getByLabel("Thời gian").selectOption("Tháng trước");
  await expect(page.getByText("Không có giao dịch phù hợp")).toBeVisible();
  await noOverflow(page);
  await page.getByRole("button", { name: "Xoá bộ lọc" }).first().click();
  await expect(page).toHaveURL(/\/transactions$/);
  await expect(row(page, "Áo khoác")).toBeVisible();

  await page.getByRole("button", { name: "Khoảng tiền" }).click();
  await page.getByRole("textbox", { name: "Từ", exact: true }).fill("100000");
  await page.getByRole("textbox", { name: "Đến", exact: true }).fill("500000");
  await page.getByRole("button", { name: "Áp dụng" }).click();
  await expect(row(page, "Bánh mì")).toHaveCount(0);
  await expect(row(page, "Áo khoác")).toBeVisible();
  await expect(page).toHaveURL(/minAmount=100000&maxAmount=500000/);

  await page.goto("/categories");
  await choose(page, "Ăn uống", "Xem giao dịch");
  await expect(row(page, "Bánh mì")).toBeVisible();
  await expect(row(page, "Áo khoác")).toHaveCount(0);
});

test("bấm được mục nằm sát mép dưới của menu, trang không tự cuộn làm trượt cú bấm", async ({ page }) => {
  await signUp(page);
  const wallet = await call<{ id: number }>(page, "POST", "/wallets", { name: "Ví chính", type: "CASH", initialBalance: "1000000" });
  const [category] = await call<{ id: number }[]>(page, "GET", "/categories?type=EXPENSE");
  for (let n = 10; n < 24; n++) {
    await call(page, "POST", "/transactions", {
      type: "EXPENSE", walletId: wallet.id, categoryId: category.id, amount: "1000", title: `Món ${n}`,
      transactionDate: new Date().toLocaleDateString("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }), clientRequestId: randomUUID(),
    });
  }
  await page.goto("/transactions");
  const button = page.getByRole("button", { name: "Thao tác với Món 16" });
  // Đặt nút sao cho mục cuối của menu rơi vào vùng chừa cho thanh điều hướng dưới
  await button.evaluate((el) => window.scrollBy({ top: el.getBoundingClientRect().top - (window.innerHeight - 200), behavior: "instant" }));
  await button.press("Enter");
  const before = await page.evaluate(() => window.scrollY);
  const item = page.getByRole("button", { name: "Xoá", exact: true });
  await item.hover();
  await page.mouse.down();
  await page.evaluate(() => new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done))));
  expect(await page.evaluate(() => window.scrollY)).toBe(before);
  await page.mouse.up();
  await expect(row(page, "Món 16")).toHaveCount(0);
});
