import { expect, logIn, PASSWORD, readMail, signUp, test } from "./support";

test("quên mật khẩu: mở liên kết trong thư, đặt mật khẩu mới rồi đăng nhập", async ({ page, context }) => {
  const email = await signUp(page);
  await page.goto("/");
  await context.clearCookies();

  await page.goto("/login");
  await page.getByRole("link", { name: "Quên mật khẩu?" }).click();
  await page.waitForURL(/\/forgot-password$/);
  await page.getByLabel("Email").fill(email);
  await page.getByRole("button", { name: "Gửi liên kết" }).click();
  await expect(page.getByRole("main").getByRole("status")).toContainText("Nếu email này đã đăng ký");

  const link = new URL((await readMail(page, email)).match(/https?:\/\/\S+/)![0]);
  expect(link.origin).toBe(process.env.APP_BASE_URL);
  await page.goto(link.pathname + link.search);
  await page.getByLabel("Mật khẩu mới", { exact: true }).fill("mat-khau-moi-456");
  await page.getByLabel("Xác nhận mật khẩu").fill("mat-khau-moi-456");
  await page.getByRole("button", { name: "Lưu mật khẩu" }).click();
  await page.waitForURL(/\/login\?reset=done$/);
  await expect(page.getByRole("main").getByRole("status")).toHaveText("Đã đổi mật khẩu. Vui lòng đăng nhập bằng mật khẩu mới.");

  await logIn(page, email, PASSWORD);
  await expect(page.locator("form").getByRole("alert")).toHaveText("Email hoặc mật khẩu không đúng");
  await logIn(page, email, "mat-khau-moi-456");
  await page.waitForURL(/\/dashboard$/);

  // Liên kết đã dùng thì không dùng lại được
  await page.goto(link.pathname + link.search);
  await page.getByLabel("Mật khẩu mới", { exact: true }).fill("mat-khau-khac-789");
  await page.getByLabel("Xác nhận mật khẩu").fill("mat-khau-khac-789");
  await page.getByRole("button", { name: "Lưu mật khẩu" }).click();
  await expect(page.getByRole("link", { name: "Gửi liên kết mới" })).toBeVisible();
});

test("mở trang đặt lại mật khẩu mà không có token", async ({ page }) => {
  await page.goto("/reset-password");
  await expect(page.getByRole("link", { name: "Gửi liên kết mới" })).toBeVisible();
});
