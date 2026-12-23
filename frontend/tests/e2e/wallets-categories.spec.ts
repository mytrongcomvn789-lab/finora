import type { Page } from "@playwright/test";
import { expect, signUp, test } from "./support";

const menuOf = (page: Page, name: string) => page.getByRole("button", { name: `Thao tác với ${name}` });
const choose = async (page: Page, name: string, action: string) => {
  // Dùng phím vì trên điện thoại, toast vừa hiện có thể che nút vài giây
  await menuOf(page, name).press("Enter");
  await page.getByRole("button", { name: action, exact: true }).click();
};
const noOverflow = async (page: Page) =>
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);

test("ví: tạo, sửa, điều chỉnh số dư, lưu trữ, xoá", async ({ page }) => {
  await signUp(page);
  await page.goto("/wallets");
  await expect(page.getByText("Chưa có ví nào")).toBeVisible();

  // Mở, đóng bằng Esc thì focus trở lại nút đã bấm
  const add = page.getByRole("button", { name: "Thêm ví" });
  await add.click();
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toBeHidden();
  await expect(add).toBeFocused();

  await add.click();
  const dialog = page.getByRole("dialog", { name: "Thêm ví" });
  await dialog.getByLabel("Tên ví").fill("Vietcombank");
  await dialog.getByLabel("Loại ví").selectOption("Tài khoản ngân hàng");
  await dialog.getByLabel("Số dư đầu kỳ").pressSequentially("5000000");
  await expect(dialog.getByLabel("Số dư đầu kỳ")).toHaveValue("5.000.000");
  await dialog.getByRole("button", { name: "Lưu" }).click();
  await expect(dialog).toBeHidden();
  await expect(page.getByLabel("Tổng số dư")).toContainText("5.000.000 ₫");

  await page.getByRole("link", { name: /Vietcombank/ }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Vietcombank" })).toBeVisible();
  await expect(page.getByRole("main").getByRole("row").filter({ hasText: "Số dư đầu kỳ" })).toContainText("+5.000.000 ₫");

  await choose(page, "Vietcombank", "Sửa");
  await page.getByLabel("Tên ví").fill("Techcombank");
  await page.getByRole("button", { name: "Lưu", exact: true }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Techcombank" })).toBeVisible();

  await page.getByRole("button", { name: "Điều chỉnh số dư" }).click();
  await page.getByRole("button", { name: "Số âm" }).click();
  await page.getByLabel("Số dư thực tế").pressSequentially("200000");
  await expect(page.getByRole("dialog")).toContainText("−5.200.000 ₫");
  await noOverflow(page);
  await page.getByRole("button", { name: "Lưu", exact: true }).click();
  await expect(page.getByText("Số dư âm", { exact: true })).toBeVisible();
  await expect(page.getByRole("main").getByRole("row").filter({ hasText: "Điều chỉnh số dư" })).toContainText("−5.200.000 ₫");

  // Biểu đồ có đủ 30 ngày và khớp số dư mới, không cần tải lại trang
  const history = page.getByRole("region", { name: "Biến động số dư", exact: true });
  await expect(history.locator(".recharts-area-curve")).toBeVisible();
  await history.getByText("Xem bảng số liệu").click();
  await expect(history.getByRole("row")).toHaveCount(31);
  await expect(history.getByRole("row").nth(1)).toContainText("−200.000 ₫");
  await expect(history.getByRole("row").nth(2)).toContainText("0 ₫");
  await noOverflow(page);

  // Đã có giao dịch nên không xoá được, chuyển sang lưu trữ
  await choose(page, "Techcombank", "Xoá");
  const confirm = page.getByRole("alertdialog");
  await confirm.getByRole("button", { name: "Xoá" }).click();
  await expect(confirm.getByRole("alert")).toContainText("Ví đã có giao dịch");
  await confirm.getByRole("button", { name: "Lưu trữ" }).click();
  await expect(confirm).toBeHidden();
  await expect(page.getByText("Đã lưu trữ", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Điều chỉnh số dư", exact: true })).toBeHidden();

  await page.getByRole("link", { name: "Tất cả ví" }).click();
  await expect(page.getByLabel("Tổng số dư")).toContainText("0 ₫");
  await page.getByText("Đã lưu trữ", { exact: true }).click();
  await expect(page.getByRole("link", { name: /Techcombank/ })).toBeVisible();
});

test("ví: ví chưa dùng thì xoá được, ví không tồn tại thì báo lỗi", async ({ page }) => {
  await signUp(page);
  await page.goto("/wallets");
  await page.getByRole("button", { name: "Thêm ví" }).click();
  await page.getByLabel("Tên ví").fill("Ví thử");
  await page.getByRole("button", { name: "Lưu", exact: true }).click();
  await page.getByRole("link", { name: /Ví thử/ }).click();
  await expect(page.getByText("Ví chưa có giao dịch")).toBeVisible();
  await expect(page.getByRole("region", { name: "Biến động số dư", exact: true })).toBeHidden();
  await choose(page, "Ví thử", "Xoá");
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).click();
  await expect(page).toHaveURL(/\/wallets$/);
  await expect(page.getByText("Chưa có ví nào")).toBeVisible();

  await page.goto("/wallets/999999999");
  await expect(page.getByRole("main").getByRole("alert")).toContainText("Không tìm thấy");
});

test("danh mục: tạo, trùng tên, sửa, lưu trữ, khôi phục, xoá", async ({ page }) => {
  await signUp(page);
  await page.goto("/categories");
  const item = (name: string) => page.getByRole("listitem").filter({ has: menuOf(page, name) });
  await expect(item("Ăn uống")).toContainText("Mặc định");

  // "Khác" chỉ sửa được
  await menuOf(page, "Khác").click();
  await expect(page.getByRole("button", { name: "Sửa", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Xoá", exact: true })).toBeHidden();
  await page.keyboard.press("Escape");

  await page.getByRole("button", { name: "Thêm danh mục" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Tên danh mục").fill("ăn uống");
  await dialog.getByRole("button", { name: "Lưu" }).click();
  await expect(dialog.getByLabel("Tên danh mục")).toHaveAccessibleDescription("Tên danh mục đã tồn tại");
  await dialog.getByLabel("Tên danh mục").fill("Cà phê");
  await dialog.getByTitle("Cà phê").click();
  await dialog.getByTitle("Tím", { exact: true }).click();
  await expect(dialog.getByRole("radio", { name: "Cà phê" })).toBeChecked();
  await noOverflow(page);
  await dialog.getByRole("button", { name: "Lưu" }).click();
  await expect(item("Cà phê")).toBeVisible();

  await choose(page, "Cà phê", "Sửa");
  await expect(dialog.getByRole("radio", { name: "Tím", exact: true })).toBeChecked();
  await dialog.getByLabel("Tên danh mục").fill("Trà sữa");
  await dialog.getByRole("button", { name: "Lưu" }).click();

  await choose(page, "Trà sữa", "Lưu trữ");
  await expect(item("Trà sữa")).toBeHidden();
  await page.getByText("Đã lưu trữ (1)").press("Enter");
  await choose(page, "Trà sữa", "Khôi phục");
  await expect(page.getByText("Đã lưu trữ (1)")).toBeHidden();

  await choose(page, "Trà sữa", "Xoá");
  await page.getByRole("alertdialog").getByRole("button", { name: "Xoá" }).click();
  await expect(item("Trà sữa")).toHaveCount(0);

  await page.getByText("Thu nhập", { exact: true }).click();
  await expect(item("Lương")).toBeVisible();
  await noOverflow(page);
});
