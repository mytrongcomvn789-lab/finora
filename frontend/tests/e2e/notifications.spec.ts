import type { Page } from "@playwright/test";
import { call, expect, signUp, test } from "./support";

const main = (page: Page) => page.getByRole("main");
const bell = (page: Page) => page.getByRole("banner").getByRole("link", { name: /thông báo/i });

/** Backend ghi thông báo ở luồng nền, còn chuông chỉ hỏi lại mỗi 60 giây. */
async function expectUnread(page: Page, count: number) {
  await expect(async () => {
    await page.reload();
    await expect(bell(page)).toHaveAccessibleName(`${count} thông báo chưa đọc`, { timeout: 3_000 });
  }).toPass({ timeout: 30_000 });
}

test("chi gần hết rồi vượt ngân sách: chuông báo, mở đúng ngân sách, đánh dấu đã đọc", async ({ page }) => {
  await signUp(page);
  await expect(bell(page)).toHaveAccessibleName("Thông báo");
  const wallet = await call<{ id: number }>(page, "POST", "/wallets", { name: "Ví chính", type: "CASH", initialBalance: "9000000", description: "" });
  const categories = await call<{ id: number; type: string }[]>(page, "GET", "/categories");
  const categoryId = categories.find(({ type }) => type === "EXPENSE")?.id;
  const today = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }).format(new Date());
  const budget = await call<{ id: number }>(page, "POST", "/budgets", {
    name: "Ăn uống tháng này", categoryId, amount: "1000000", period: "MONTHLY", startDate: `${today.slice(0, 8)}01`, endDate: null,
  });
  const spend = (amount: string) => call(page, "POST", "/transactions", {
    type: "EXPENSE", amount, walletId: wallet.id, toWalletId: null, categoryId, title: "", note: "", transactionDate: today, clientRequestId: crypto.randomUUID(),
  });

  await page.goto("/notifications");
  await expect(main(page)).toContainText("Chưa có thông báo nào");
  await expect(main(page).getByRole("button", { name: "Đánh dấu tất cả đã đọc" })).toBeDisabled();
  await spend("850000");
  await expectUnread(page, 1);
  await spend("300000");
  await expectUnread(page, 2);

  const items = main(page).getByRole("listitem");
  await expect(items).toHaveCount(2);
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
  // Mở một thông báo rồi quay lại: vẫn ở tab Chưa đọc, chỉ còn thông báo kia
  await main(page).getByText("Chưa đọc", { exact: true }).first().click();
  await expect(page).toHaveURL(/\?tab=unread$/);
  await items.first().getByRole("link").click();
  await expect(page).toHaveURL(new RegExp(`/budgets/${budget.id}$`));
  await expect(bell(page)).toHaveAccessibleName("1 thông báo chưa đọc");
  await page.goBack();
  await expect(page).toHaveURL(/\/notifications\?tab=unread$/);
  await expect(items).toHaveCount(1);

  await main(page).getByRole("button", { name: "Đánh dấu tất cả đã đọc" }).click();
  await expect(main(page)).toContainText("Bạn đã đọc hết thông báo");
  await expect(bell(page)).toHaveAccessibleName("Thông báo");
  await main(page).getByText("Tất cả", { exact: true }).click();
  await expect(items).toHaveCount(2);
});
