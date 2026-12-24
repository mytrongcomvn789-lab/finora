import { readFile } from "node:fs/promises";
import type { Page } from "@playwright/test";
import { addMonths, todayInVietnam } from "../../src/lib/date";
import { call, expect, signUp, test } from "./support";

const today = todayInVietnam();
const main = (page: Page) => page.getByRole("main");
const filter = (page: Page, name: string) => main(page).getByRole("combobox", { name, exact: true });
const tab = (page: Page, name: string) => main(page).getByRole("group", { name: "Loại báo cáo" }).getByText(name, { exact: true });
const noOverflow = async (page: Page) => expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);

async function seed(page: Page) {
  await signUp(page);
  const wallet = (name: string, initialBalance: string) => call<{ id: number }>(page, "POST", "/wallets", { name, type: "CASH", initialBalance, description: "" });
  const [cash, bank] = [await wallet("Ví chính", "9000000"), await wallet("Ngân hàng", "0")];
  const categories = await call<{ id: number; name: string; type: string }[]>(page, "GET", "/categories?status=ALL");
  const add = (type: string, amount: string, title: string, category: string | null, transactionDate = today) =>
    call(page, "POST", "/transactions", {
      type, amount, title, transactionDate, walletId: cash.id, toWalletId: type === "TRANSFER" ? bank.id : null,
      categoryId: categories.find((item) => item.name === category && item.type === type)?.id ?? null, note: "", clientRequestId: crypto.randomUUID(),
    });
  await add("INCOME", "10000000", "Lương", "Lương");
  await add("EXPENSE", "850000", "Đi chợ", "Ăn uống");
  await add("EXPENSE", "150000", "Áo mưa", "Mua sắm");
  await add("TRANSFER", "1000000", "Gửi ngân hàng", null);
  await add("EXPENSE", "1200000", "Liên hoan", "Ăn uống", addMonths(`${today.slice(0, 8)}01`, -1));
}

test("bốn báo cáo đúng số và bộ lọc nằm trên địa chỉ", async ({ page }) => {
  await seed(page);
  await page.goto("/reports");

  // Thu chi: chuyển tiền và số dư đầu kỳ không bị tính
  const totals = main(page).getByRole("region", { name: /^Chi tiết theo/ }).getByRole("row").last();
  await expect(totals).toHaveText("Tổng10.000.000 ₫1.000.000 ₫9.000.000 ₫");
  await filter(page, "Danh mục").selectOption("Ăn uống");
  await expect(totals).toHaveText("Tổng0 ₫850.000 ₫−850.000 ₫");
  await expect(page).toHaveURL(/categoryId=\d+/);
  // Chỉ xem thu thì danh mục chi không còn hợp
  await filter(page, "Loại").selectOption("INCOME");
  await expect(page).toHaveURL(/\?type=INCOME$/);
  await expect(totals).toHaveText("Tổng10.000.000 ₫0 ₫10.000.000 ₫");
  await filter(page, "Loại").selectOption("");

  // Danh mục
  await tab(page, "Danh mục").click();
  await expect(page).toHaveURL(/\?tab=category$/);
  const food = main(page).getByRole("link", { name: /Ăn uống/ });
  await expect(food).toContainText("850.000 ₫85%");
  await filter(page, "Thời gian").selectOption("LAST_MONTH");
  await expect(food).toContainText("1.200.000 ₫100%");
  await page.reload();
  await expect(food).toContainText("1.200.000 ₫100%");
  await noOverflow(page);
  await food.click();
  await expect(page).toHaveURL(/\/transactions\?.*categoryId=/);
  await expect(main(page)).toContainText("Liên hoan");

  // Dòng tiền
  await page.goto("/reports?tab=cash-flow");
  await expect(main(page).getByRole("region", { name: /^Chi tiết theo/ }).getByRole("row").last()).toContainText("9.000.000 ₫");
  await expect(main(page).locator(".recharts-bar-rectangle path")).toHaveCount(1);
  await noOverflow(page);

  // Theo ví: có cả chuyển tiền và số dư đầu kỳ, tự chọn ví đầu tiên
  await tab(page, "Theo ví").click();
  const wallet = filter(page, "Ví");
  await wallet.selectOption("Ví chính");
  const entries = main(page).getByRole("table", { name: "Các giao dịch của ví" });
  await expect(entries.getByRole("row")).toHaveCount(6);
  await expect(main(page)).toContainText("19.000.000 ₫");
  await expect(main(page)).toContainText("15.800.000 ₫");
  await wallet.selectOption("Ngân hàng");
  await expect(main(page)).toContainText("Gửi ngân hàng");
  await noOverflow(page);

  // Khoảng không có gì
  await page.goto("/reports?range=LAST_YEAR&tab=category&type=INCOME");
  await expect(main(page)).toContainText("Chưa có khoản thu trong khoảng này");
});

test("xuất Excel và PDF theo bộ lọc đang xem", async ({ page }) => {
  await seed(page);
  await page.goto("/reports?tab=category&type=INCOME");
  for (const [label, extension, signature] of [["Excel (.xlsx)", "xlsx", "PK"], ["PDF", "pdf", "%PDF"]]) {
    await main(page).getByRole("button", { name: "Xuất file" }).click();
    const request = page.waitForRequest(/\/reports\/export/);
    const download = page.waitForEvent("download");
    await main(page).getByRole("button", { name: label, exact: true }).click();
    const query = new URL((await request).url()).searchParams;
    expect(query.get("report")).toBe("CATEGORY");
    expect(query.get("categoryType")).toBe("INCOME");
    const file = await download;
    expect(file.suggestedFilename()).toMatch(new RegExp(`\\.${extension}$`));
    expect((await readFile(await file.path())).subarray(0, signature.length).toString()).toBe(signature);
    await expect(page.getByText(`Đã tải ${file.suggestedFilename()}`)).toBeVisible();
  }

  // Backend từ chối thì báo lý do và không tải gì
  await page.goto("/reports?range=CUSTOM&from=2015-01-01&to=2026-01-01");
  await main(page).getByRole("button", { name: "Xuất file" }).click();
  await main(page).getByRole("button", { name: "PDF", exact: true }).click();
  await expect(page.locator("[data-sonner-toast][data-type=error]")).toBeVisible();
});

test("chưa có ví thì mời thêm ví", async ({ page }) => {
  await signUp(page);
  await page.goto("/reports");
  await expect(main(page).locator('a[href="/wallets"]')).toBeVisible();
});
