import { expect, logIn, newEmail, signUp, test } from "./support";

test("đăng ký, đăng xuất rồi đăng nhập lại đúng trang đang mở", async ({ page, isMobile }) => {
  const email = await signUp(page);
  await page.getByRole("button", isMobile ? { name: "Menu", exact: true } : { name: /^Tài khoản: / }).click();
  await expect(page.getByText(email).filter({ visible: true })).toBeVisible();
  await page.getByRole("button", { name: "Đăng xuất" }).filter({ visible: true }).click();
  await page.waitForURL(/\/login$/);

  await page.goto("/wallets?tab=archived");
  await expect(page).toHaveURL(/\/login\?next=/);
  await logIn(page, email);
  await page.waitForURL(/\/wallets\?tab=archived$/);
});

test("phiên hết hạn thì về trang đăng nhập, không lặp vô hạn", async ({ page, context }) => {
  await context.addCookies([{ name: "FINORA_SESSION", value: "Y3U=", domain: "localhost", path: "/" }]);
  await page.goto("/budgets");
  await expect(page).toHaveURL(/\/login\?next=%2Fbudgets$/);
  await expect(page.getByRole("button", { name: "Đăng nhập" })).toBeEnabled();
});

test("email đã dùng và mật khẩu sai được báo đúng chỗ", async ({ page, context }) => {
  const email = await signUp(page);
  await page.goto("/"); // rời trang riêng tư trước, nếu không phiên mất sẽ tự chuyển trang
  await context.clearCookies();
  await page.goto("/register");
  await page.getByLabel("Họ và tên").fill("An");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu", { exact: true }).fill("matkhau123");
  await page.getByLabel("Xác nhận mật khẩu").fill("matkhau123");
  await page.getByRole("button", { name: "Tạo tài khoản" }).click();
  await expect(page.getByLabel("Email")).toHaveAccessibleDescription("Email đã được đăng ký");

  await page.goto("/login");
  await logIn(page, email, "sai-mat-khau");
  await expect(page.locator("form").getByRole("alert")).toHaveText("Email hoặc mật khẩu không đúng");
});

test("thử sai quá nhiều lần thì báo thời gian chờ", async ({ page }) => {
  const email = newEmail();
  await page.goto("/login");
  const alert = page.locator("form").getByRole("alert");
  // Lượt hồi dần nên có thể cần hơn 6 lần nếu máy chậm
  for (let i = 0; i < 12; i++) {
    const response = page.waitForResponse((r) => r.url().endsWith("/auth/login"));
    await logIn(page, email, "sai-mat-khau");
    if ((await response).status() === 429) break;
  }
  await expect(alert).toHaveText(/^Bạn đã thử quá nhiều lần\. Vui lòng thử lại sau \d+ giây\.$/);
});
