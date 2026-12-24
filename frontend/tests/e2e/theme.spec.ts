import { expect, test } from "@playwright/test";

test("trang chủ không vỡ bố cục và không có lỗi console", async ({ page }) => {
  const problems: string[] = [];
  page.on("console", (message) => message.type() === "error" && problems.push(message.text()));
  page.on("pageerror", (error) => problems.push(error.message));
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1, name: "Biết rõ tiền của bạn đang đi đâu" })).toBeVisible();
  await expect(page.locator("html")).toHaveAttribute("lang", "vi");
  await expect(page.getByRole("radio", { name: "Theo hệ thống" })).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
  expect(await page.evaluate(() => getComputedStyle(document.body).fontFamily)).toContain("Be Vietnam Pro");
  expect(problems).toEqual([]);
});

/** T-UI-1 */
test("chuyển sáng/tối và nhớ sau khi tải lại", async ({ page }) => {
  await page.goto("/");
  const background = () => page.evaluate(() => getComputedStyle(document.body).backgroundColor);
  // Chọn bằng bàn phím: trên điện thoại, nút công cụ của Next.js dev che mất góc trái dưới
  await page.getByRole("radio", { name: "Tối" }).press("Space");
  await expect.poll(background).toBe("rgb(17, 17, 19)");
  await page.reload();
  await expect(page.getByRole("radio", { name: "Tối" })).toBeChecked();
  expect(await background()).toBe("rgb(17, 17, 19)");
  await page.getByRole("radio", { name: "Sáng" }).press("Space");
  await expect.poll(background).toBe("rgb(255, 255, 255)");
});

test("theo chế độ tối của hệ thống", async ({ page }) => {
  await page.emulateMedia({ colorScheme: "dark" });
  await page.goto("/");
  await expect(page.locator("html")).toHaveClass(/dark/);
});

test("trang giới thiệu dẫn tới đăng ký, đăng nhập và có ảnh minh hoạ", async ({ page }) => {
  await page.goto("/");
  await expect(page).toHaveTitle("Finora · Quản lý tài chính cá nhân");
  // Chỉ một ảnh hiện ra trong bốn ảnh, và ảnh đó tải được
  const preview = page.getByRole("img", { name: /^Trang Tổng quan/ });
  await expect(preview).toHaveCount(1);
  await preview.scrollIntoViewIfNeeded();
  await expect.poll(() => preview.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
  await page.getByRole("link", { name: "Đăng nhập" }).click();
  await expect(page).toHaveURL(/\/login/);
  await page.goto("/");
  await page.getByRole("link", { name: "Tạo tài khoản" }).click();
  await expect(page).toHaveURL(/\/register$/);
});
