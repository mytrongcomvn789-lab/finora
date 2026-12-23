import { SCREENS } from "../../src/components/wireframe/screens";
import { expect, signUp, test } from "./support";

const AUTH = { "/login": "Đăng nhập", "/register": "Tạo tài khoản", "/forgot-password": "Quên mật khẩu", "/reset-password": "Đặt lại mật khẩu" };
const DONE = { "/dashboard": "Tổng quan", "/profile": "Hồ sơ", "/settings": "Cài đặt", "/wallets": "Ví", "/categories": "Danh mục", "/transactions": "Giao dịch", "/transactions/new": "Thêm giao dịch", "/notifications": "Thông báo" };
const PAGES = [
  ...Object.entries(DONE),
  ...Object.entries(SCREENS).map(([path, { title }]) => [`/${path.replace("[id]", "1")}`, title]),
  ...Object.entries(AUTH),
];

test.beforeEach(async ({ page }) => void (await signUp(page)));

// Chia nhóm để các nhóm chạy song song
const GROUPS = 4;
for (let group = 0; group < GROUPS; group++) {
  test(`mọi màn hình mở được, không tràn ngang, không lỗi console (${group + 1}/${GROUPS})`, async ({ page }) => {
    const problems: string[] = [];
    page.on("console", (message) => message.type() === "error" && problems.push(`${page.url()} ${message.text()}`));
    page.on("pageerror", (error) => problems.push(`${page.url()} ${error.message}`));
    for (const [path, title] of PAGES.filter((_, index) => index % GROUPS === group)) {
      await page.goto(path);
      await expect(page.getByRole("heading", { level: 1, name: title })).toBeAttached();
      await expect(page).toHaveTitle(`${title} · Finora`);
      const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
      expect(overflow, path).toBeLessThanOrEqual(0);
    }
    expect(problems).toEqual([]);
  });
}

test("đường dẫn lạ trả 404", async ({ page }) => {
  expect((await page.goto("/khong-co"))?.status()).toBe(404);
});

test("điều hướng đánh dấu đúng mục đang xem", async ({ page, isMobile }) => {
  await page.goto("/dashboard");
  const nav = page.getByRole("navigation", { name: "Điều hướng chính" });
  await expect(nav.getByRole("link", { name: "Tổng quan" })).toHaveAttribute("aria-current", "page");
  await nav.getByRole("link", { name: "Ngân sách" }).click();
  await expect(page).toHaveURL(/\/budgets$/);
  await expect(nav.getByRole("link", { name: "Ngân sách" })).toHaveAttribute("aria-current", "page");
  await expect(nav.locator("[aria-current]")).toHaveCount(1);
  await expect(nav.getByRole("link")).toHaveCount(isMobile ? 4 : 10);
});

test("menu điện thoại: giữ focus, đóng bằng Esc, tự đóng khi chuyển trang", async ({ page, isMobile }) => {
  test.skip(!isMobile, "chỉ có dưới lg");
  await page.goto("/dashboard");
  const trigger = page.getByRole("button", { name: "Menu", exact: true });
  const menu = page.getByRole("dialog", { name: "Menu" });
  await trigger.click();
  await expect(menu).toBeVisible();
  expect(await page.evaluate(() => !!document.activeElement?.closest("dialog"))).toBe(true);
  await page.keyboard.press("Escape");
  await expect(menu).toBeHidden();
  await expect(trigger).toBeFocused();

  await trigger.click();
  await page.mouse.click(180, 20);
  await expect(menu).toBeHidden();

  await trigger.click();
  await menu.getByRole("link", { name: "Ví", exact: true }).click();
  await expect(page).toHaveURL(/\/wallets$/);
  await expect(menu).toBeHidden();
});

test("phím Tab đầu tiên tới liên kết bỏ qua điều hướng", async ({ page }) => {
  await page.goto("/dashboard");
  await page.keyboard.press("Tab");
  const skip = page.getByRole("link", { name: "Tới nội dung chính" });
  await expect(skip).toBeFocused();
  await expect(skip).toBeInViewport();
  await page.keyboard.press("Enter");
  await expect(page.locator("#main")).toBeFocused();
});
