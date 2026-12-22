import { expect, logIn, PASSWORD, signUp, test } from "./support";

test("đổi tên hiện ngay ở menu và còn sau khi tải lại", async ({ page, isMobile }) => {
  await signUp(page);
  await page.goto("/profile");
  await page.getByLabel("Họ và tên").fill("Trần Thị Bình");
  await page.getByRole("button", { name: "Lưu", exact: true }).click();
  await expect(page.getByText("Đã lưu hồ sơ")).toBeVisible();
  if (!isMobile) await expect(page.getByRole("button", { name: "Tài khoản: Trần Thị Bình" })).toBeVisible();
  await page.reload();
  await expect(page.getByLabel("Họ và tên")).toHaveValue("Trần Thị Bình");
});

test("đổi mật khẩu giữ máy này, đăng xuất máy khác", async ({ page, browser, baseURL }) => {
  const email = await signUp(page);
  const other = await (await browser.newContext({ baseURL })).newPage();
  await other.goto("/login");
  await logIn(other, email);
  await other.waitForURL(/\/dashboard$/);

  await page.goto("/profile");
  await page.getByLabel("Mật khẩu hiện tại").fill(PASSWORD);
  await page.getByLabel("Mật khẩu mới").fill("mat-khau-moi-456");
  await page.getByLabel("Xác nhận mật khẩu").fill("mat-khau-moi-456");
  await page.getByRole("button", { name: "Đổi mật khẩu" }).click();
  await expect(page.getByText("Đã đổi mật khẩu", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByLabel("Email")).toHaveValue(email);

  await other.reload();
  await expect(other).toHaveURL(/\/login/);
  await logIn(other, email, "mat-khau-moi-456");
  await other.waitForURL(/\/dashboard$/);
  await other.context().close();
});

test("cài đặt áp dụng ngay và theo tài khoản sang trình duyệt khác", async ({ page, browser, baseURL }) => {
  const email = await signUp(page);
  await page.goto("/settings");
  await page.getByText("Tối", { exact: true }).click();
  await page.getByText("2026-12-31").click();
  await page.getByText("1,250,000 ₫").first().click();
  const budgetAlerts = page.getByRole("switch", { name: /^Ngân sách/ });
  await budgetAlerts.click();
  await expect(budgetAlerts).not.toBeChecked();
  await expect(page.locator("html")).toHaveClass(/dark/);
  await expect(page.getByText(/Xem trước: \d{4}-\d{2}-\d{2} · 1,250,000/)).toBeVisible();
  await expect(page.getByRole("switch", { name: /^Tài khoản/ })).toBeDisabled();
  await page.waitForLoadState("networkidle");

  const other = await (await browser.newContext({ baseURL, colorScheme: "light" })).newPage();
  await other.goto("/login");
  await expect(other.locator("html")).not.toHaveClass(/dark/);
  await logIn(other, email);
  await other.waitForURL(/\/dashboard$/);
  await expect(other.locator("html")).toHaveClass(/dark/);
  await other.goto("/settings");
  await expect(other.getByRole("radio", { name: "2026-12-31" })).toBeChecked();
  await expect(other.getByRole("switch", { name: /^Ngân sách/ })).not.toBeChecked();
  await expect(other.getByRole("switch", { name: /^Mục tiêu/ })).toBeChecked();
  await other.context().close();
});

test("menu tài khoản: đóng bằng Esc và mở được trang hồ sơ", async ({ page, isMobile }) => {
  test.skip(isMobile, "trên điện thoại nằm trong menu chung");
  await signUp(page);
  const trigger = page.getByRole("button", { name: /^Tài khoản: / });
  const profile = page.getByRole("link", { name: "Hồ sơ" });
  await trigger.click();
  await expect(profile).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(profile).toBeHidden();
  await trigger.click();
  await profile.click();
  await expect(page).toHaveURL(/\/profile$/);
  await expect(profile).toBeHidden();
});
