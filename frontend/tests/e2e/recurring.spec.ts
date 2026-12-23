import type { Page } from "@playwright/test";
import { call, expect, signUp, test } from "./support";

const main = (page: Page) => page.getByRole("main");

/** Playwright tự bật backend với bộ lập lịch chạy vài giây một lần; backend mở sẵn chỉ chạy mỗi giờ. */
async function reloadUntil(page: Page, check: () => Promise<void>) {
  await expect(async () => {
    await page.reload();
    await check();
  }, "bộ lập lịch chưa chạy; nếu đang mở sẵn backend thì tắt đi rồi chạy lại test").toPass({ timeout: 30_000 });
}

test("đặt lịch, xác nhận kỳ chờ với số tiền đã sửa, lịch sử theo giao dịch", async ({ page }) => {
  await signUp(page);
  await call(page, "POST", "/wallets", { name: "Ví chính", type: "CASH", initialBalance: "9000000", description: "" });

  await page.goto("/recurring");
  await main(page).getByRole("button", { name: "Thêm định kỳ" }).click();
  const form = page.getByRole("dialog", { name: "Thêm định kỳ" });
  await form.getByLabel("Tên").fill("Tiền điện");
  await form.getByLabel("Số tiền").fill("450000");
  await form.getByLabel("Ví", { exact: true }).selectOption({ label: await form.getByRole("option", { name: /Ví chính/ }).innerText() });
  await form.getByText("Hoá đơn và tiện ích").click();
  await form.getByText("Chờ xác nhận", { exact: true }).click();
  await form.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(form).toBeHidden();
  await expect(main(page).getByRole("link", { name: "Tiền điện" })).toBeVisible();

  // Kỳ hôm nay chờ xác nhận, chưa trừ tiền
  const pending = main(page).getByRole("form", { name: "Tiền điện, Hôm nay" });
  await reloadUntil(page, () => expect(pending).toBeVisible({ timeout: 3_000 }));
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
  await pending.getByLabel("Số tiền chi").fill("520000");
  await pending.getByRole("button", { name: "Xác nhận" }).press("Enter");
  await expect(pending).toBeHidden();

  // Lịch sử dẫn tới giao dịch vừa ghi; xoá giao dịch thì lịch sử nói rõ
  await main(page).getByRole("link", { name: "Tiền điện" }).click();
  await expect(page).toHaveURL(/\/recurring\/\d+$/);
  const history = main(page).getByRole("region", { name: "Lịch sử các kỳ" });
  await expect(history).toContainText("Đã ghi");
  await expect(history).toContainText("520.000 ₫");
  await history.getByRole("link", { name: "Mở giao dịch của kỳ Hôm nay" }).click();
  await expect(main(page).getByLabel("Số tiền")).toHaveValue("520.000");
  await page.goto("/transactions");
  await expect(main(page).getByRole("row", { name: /Tiền điện/ })).toContainText("−520.000 ₫");
  await main(page).getByRole("button", { name: "Thao tác với Tiền điện" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await expect(main(page).getByRole("row", { name: /Tiền điện/ })).toHaveCount(0);

  await page.goto("/recurring");
  await main(page).getByRole("link", { name: "Tiền điện" }).click();
  await expect(history).toContainText("Giao dịch của kỳ này đã bị xoá.");
});

test("bỏ qua kỳ tới, tạm dừng, tiếp tục, đổi ví và xoá lịch", async ({ page }) => {
  await signUp(page);
  const wallet = (name: string) => call<{ id: number }>(page, "POST", "/wallets", { name, type: "CASH", initialBalance: "0", description: "" });
  const [first, second] = [await wallet("Ví chính"), await wallet("Ví phụ")];
  const categories = await call<{ id: number; type: string }[]>(page, "GET", "/categories");
  const rule = await call<{ id: number }>(page, "POST", "/recurring-transactions", {
    name: "Tiền nhà", type: "EXPENSE", amount: "3000000", walletId: first.id, toWalletId: null, note: "", frequency: "MONTHLY", mode: "AUTO",
    categoryId: categories.find(({ type }) => type === "EXPENSE")?.id, startDate: "2099-01-31", endDate: null,
  });
  await page.goto(`/recurring/${rule.id}`);
  const act = async (name: string) => {
    await main(page).getByRole("button", { name: "Thao tác với Tiền nhà" }).press("Enter");
    await page.getByRole("button", { name, exact: true }).click();
  };
  await act("Bỏ qua kỳ 31/01/2099");
  await expect(main(page).getByRole("region", { name: "Lịch sử các kỳ" })).toContainText("Đã bỏ qua");
  await expect(main(page)).toContainText("28/02/2099");
  // Menu đang đóng cũng có mục "Tạm dừng"
  const badge = main(page).getByText("Tạm dừng", { exact: true }).filter({ visible: true });
  await act("Tạm dừng");
  await expect(badge).toBeVisible();
  await act("Tiếp tục");
  await expect(badge).toHaveCount(0);

  // Đang có lịch thì không xoá được ví, và app nói đúng lý do
  await act("Sửa");
  const edit = page.getByRole("dialog", { name: "Sửa giao dịch định kỳ" });
  await edit.getByLabel("Ví", { exact: true }).selectOption(String(second.id));
  await edit.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(edit).toBeHidden();
  await expect(main(page)).toContainText("Ví phụ");
  await page.goto(`/wallets/${second.id}`);
  await main(page).getByRole("button", { name: "Thao tác với Ví phụ" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).press("Enter");
  await expect(page.getByRole("alertdialog")).toContainText("Ví đang được giao dịch định kỳ sử dụng");

  await page.goto(`/recurring/${rule.id}`);
  await act("Xoá");
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).press("Enter");
  await expect(page).toHaveURL(/\/recurring$/);
  await expect(main(page)).toContainText("Chưa có giao dịch định kỳ nào");
});
