import type { Page } from "@playwright/test";
import { addMonths, dateRanges, formatDate, todayInVietnam } from "../../src/lib/date";
import { call, expect, signUp, test } from "./support";

const today = todayInVietnam();
const monthStart = dateRanges(today).month.from;
const main = (page: Page) => page.getByRole("main");

test("tạo, theo dõi, xem kỳ trước, sửa và xoá ngân sách", async ({ page }) => {
  await signUp(page);
  const wallet = await call<{ id: number }>(page, "POST", "/wallets", { name: "Ví chính", type: "CASH", initialBalance: "9000000", description: "" });
  const categories = await call<{ id: number; name: string }[]>(page, "GET", "/categories?status=ALL");
  const idOf = (name: string) => categories.find((item) => item.name === name)?.id;
  const spend = (amount: string, category: string, transactionDate: string, title: string) =>
    call(page, "POST", "/transactions", { type: "EXPENSE", amount, transactionDate, walletId: wallet.id, toWalletId: null, categoryId: idOf(category), title, note: "", clientRequestId: crypto.randomUUID() });
  await spend("850000", "Ăn uống", today, "Đi chợ");
  await spend("300000", "Mua sắm", today, "Áo mưa");
  await spend("1200000", "Ăn uống", addMonths(monthStart, -1), "Liên hoan");

  // Tạo bằng form
  await page.goto("/budgets");
  await main(page).getByRole("button", { name: "Thêm ngân sách" }).click();
  const dialog = page.getByRole("dialog", { name: "Thêm ngân sách" });
  await dialog.getByLabel("Áp dụng cho").selectOption("Ăn uống");
  await expect(dialog.getByLabel("Tên ngân sách")).toHaveValue("Ăn uống");
  await dialog.getByLabel("Mức chi tối đa").fill("1000000");
  await expect(dialog.getByRole("button", { name: /^Ngày bắt đầu/ })).toContainText(formatDate(monthStart));
  await dialog.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(dialog).toBeHidden();
  const card = main(page).getByRole("link", { name: /Ăn uống/ });
  await expect(card).toContainText("850.000 ₫");
  await expect(card).toContainText("Đã dùng 85% · Gần hết");
  await expect(card).toContainText("Còn lại150.000 ₫");

  // Không tạo được ngân sách thứ hai cùng danh mục và loại kỳ
  await main(page).getByRole("button", { name: "Thêm ngân sách" }).click();
  await dialog.getByLabel("Áp dụng cho").selectOption("Ăn uống");
  await dialog.getByLabel("Mức chi tối đa").fill("5000");
  await dialog.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(dialog.getByLabel("Áp dụng cho")).toHaveAttribute("aria-invalid", "true");
  await dialog.getByRole("button", { name: "Huỷ" }).click();

  // Ngân sách tổng bắt đầu từ tháng trước: có kỳ cũ để xem lại
  const total = await call<{ id: number }>(page, "POST", "/budgets", { name: "Cả tháng", categoryId: null, amount: "1100000", period: "MONTHLY", startDate: addMonths(monthStart, -1), endDate: null });
  await page.goto(`/budgets/${total.id}`);
  const rows = main(page).getByRole("region", { name: "Khoản chi trong kỳ" }).getByRole("row");
  await expect(main(page)).toContainText("Đã dùng 104,5% · Vượt ngân sách");
  await expect(main(page)).toContainText("Vượt50.000 ₫");
  await expect(rows).toHaveCount(3);
  const history = main(page).getByRole("region", { name: "Chi tiêu qua các kỳ" }).first();
  await expect(history.locator(".recharts-bar-rectangle path")).toHaveCount(2);
  await main(page).getByLabel("Kỳ đang xem").selectOption({ index: 1 });
  await expect(rows).toHaveCount(2);
  await expect(rows.last()).toContainText("Liên hoan");
  await expect(main(page)).toContainText("Vượt100.000 ₫");
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);

  // Sửa mức chi thì tính lại ngay
  await main(page).getByLabel("Kỳ đang xem").selectOption({ index: 0 });
  await main(page).getByRole("button", { name: "Thao tác với Cả tháng" }).press("Enter");
  await page.getByRole("button", { name: "Sửa", exact: true }).click();
  const edit = page.getByRole("dialog", { name: "Sửa ngân sách" });
  await edit.getByLabel("Mức chi tối đa").fill("2300000");
  await edit.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(main(page)).toContainText("Đã dùng 50%");

  // Trang tổng quan: dùng nhiều nhất đứng trước
  await page.goto("/dashboard");
  const progress = main(page).getByRole("region", { name: "Tiến độ ngân sách" });
  await expect(progress.getByRole("progressbar")).toHaveCount(2);
  await expect(progress.getByRole("listitem").first()).toContainText("Ăn uống");
  await progress.getByRole("link", { name: /Cả tháng/ }).click();

  await main(page).getByRole("button", { name: "Thao tác với Cả tháng" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).press("Enter");
  await expect(page).toHaveURL(/\/budgets$/);
  await expect(main(page).getByRole("link", { name: /Ăn uống/ })).toBeVisible();
  await expect(main(page).getByRole("link", { name: /Cả tháng/ })).toHaveCount(0);
});
