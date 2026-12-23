import type { Page } from "@playwright/test";
import { call, expect, signUp, test } from "./support";

const main = (page: Page) => page.getByRole("main");

test("tạo mục tiêu, góp, rút, sửa từ lịch sử, đổi trạng thái và xoá", async ({ page }) => {
  await signUp(page);
  await call(page, "POST", "/wallets", { name: "Ví chính", type: "CASH", initialBalance: "9000000", description: "" });

  await page.goto("/goals");
  await main(page).getByRole("button", { name: "Thêm mục tiêu" }).click();
  const form = page.getByRole("dialog", { name: "Thêm mục tiêu" });
  await form.getByLabel("Tên mục tiêu").fill("Laptop");
  await form.getByLabel("Số tiền mục tiêu").fill("5000000");
  await form.getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(form).toBeHidden();
  const card = main(page).getByRole("link", { name: /Laptop/ });
  await expect(card).toContainText("Đã đạt 0%");
  await card.click();
  await expect(main(page)).toContainText("Chưa góp lần nào");
  await expect(main(page).getByRole("button", { name: "Rút tiền" })).toBeDisabled();

  // Góp và rút
  const move = async (title: string, amount: string) => {
    await main(page).getByRole("button", { name: title }).click();
    const dialog = page.getByRole("dialog", { name: title });
    await dialog.getByLabel("Số tiền").fill(amount);
    await dialog.getByRole("button", { name: "Lưu" }).press("Enter");
    await expect(dialog).toBeHidden();
  };
  await move("Góp tiền", "2000000");
  await expect(main(page)).toContainText("Đã đạt 40%");
  await move("Rút tiền", "500000");
  await expect(main(page)).toContainText("Đã đạt 30%");
  const history = main(page).getByRole("region", { name: "Lịch sử góp và rút" });
  await expect(history.getByRole("listitem")).toHaveCount(2);
  await expect(history).toContainText("Rút về Ví chính");
  await expect(history).toContainText("−500.000 ₫");
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);

  // Sửa lần góp ở form giao dịch: có ghi chú, lưu xong về lại mục tiêu, đủ tiền thì tự hoàn thành
  await history.getByRole("button", { name: "Thao tác với Góp từ Ví chính" }).press("Enter");
  await page.getByRole("button", { name: "Sửa", exact: true }).click();
  await expect(main(page)).toContainText("Sẽ ghi nhận là góp cho mục tiêu “Laptop”.");
  await main(page).getByLabel("Số tiền").fill("5500000");
  await main(page).getByRole("button", { name: "Lưu" }).press("Enter");
  await expect(page).toHaveURL(/\/goals\/\d+$/);
  await expect(main(page)).toContainText("Đã đạt 100%");
  await expect(main(page).getByText("Hoàn thành", { exact: true })).toBeVisible();

  // Xoá lần rút rồi hoàn tác
  await history.getByRole("button", { name: "Thao tác với Rút về Ví chính" }).press("Enter");
  await page.getByRole("button", { name: "Xoá", exact: true }).click();
  await expect(main(page)).toContainText("Đã đạt 110%");
  await page.getByRole("button", { name: "Hoàn tác" }).press("Enter");
  await expect(main(page)).toContainText("Đã đạt 100%");
  await expect(history.getByRole("listitem")).toHaveCount(2);

  // Huỷ thì không góp được nữa, mở lại thì được
  const act = async (name: string) => {
    await main(page).getByRole("button", { name: "Thao tác với Laptop" }).press("Enter");
    await page.getByRole("button", { name, exact: true }).click();
  };
  await act("Huỷ mục tiêu");
  await expect(main(page)).toContainText("Mục tiêu đã huỷ.");
  await expect(main(page).getByRole("button", { name: "Góp tiền" })).toHaveCount(0);
  await act("Mở lại");
  await expect(main(page).getByRole("button", { name: "Góp tiền" })).toBeVisible();

  // Ví dẫn về mục tiêu; đang gắn mục tiêu thì không xoá được
  await main(page).getByRole("link", { name: "Laptop" }).click();
  await expect(page).toHaveURL(/\/wallets\/\d+$/);
  await act("Xoá");
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).press("Enter");
  await expect(page.getByRole("alertdialog")).toContainText("Ví đang gắn mục tiêu tiết kiệm");
  await page.keyboard.press("Escape");
  await main(page).getByRole("link", { name: "Xem mục tiêu tiết kiệm" }).click();
  // Trang ví cũng có nút "Thao tác với Laptop"; bấm sớm là bấm nhầm trang
  await expect(page).toHaveURL(/\/goals\/\d+$/);

  // Xoá mục tiêu nhưng ví và tiền vẫn còn
  await act("Xoá");
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).press("Enter");
  await expect(page).toHaveURL(/\/goals$/);
  await expect(main(page)).toContainText("Chưa có mục tiêu nào");
  await page.goto("/wallets");
  await expect(main(page).getByRole("link", { name: /Laptop/ })).toContainText("5.000.000 ₫");
});
