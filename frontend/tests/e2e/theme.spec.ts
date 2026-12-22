import { expect, test } from "@playwright/test";

test("trang chủ không vỡ bố cục và không có lỗi console", async ({ page }) => {
  const problems: string[] = [];
  page.on("console", (message) => message.type() === "error" && problems.push(message.text()));
  page.on("pageerror", (error) => problems.push(error.message));
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1, name: "Finora" })).toBeVisible();
  await expect(page.locator("html")).toHaveAttribute("lang", "vi");
  await expect(page.getByRole("radio", { name: "Theo hệ thống" })).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(0);
  expect(await page.evaluate(() => getComputedStyle(document.body).fontFamily)).toContain("Be Vietnam Pro");
  expect(problems).toEqual([]);
});

test("chuyển sáng/tối và nhớ sau khi tải lại", async ({ page }) => {
  await page.goto("/");
  const background = () => page.evaluate(() => getComputedStyle(document.body).backgroundColor);
  await page.getByText("Tối", { exact: true }).click();
  await expect.poll(background).toBe("rgb(17, 17, 19)");
  await page.reload();
  await expect(page.getByRole("radio", { name: "Tối" })).toBeChecked();
  expect(await background()).toBe("rgb(17, 17, 19)");
  await page.getByText("Sáng", { exact: true }).click();
  await expect.poll(background).toBe("rgb(255, 255, 255)");
});

test("theo chế độ tối của hệ thống", async ({ page }) => {
  await page.emulateMedia({ colorScheme: "dark" });
  await page.goto("/");
  await expect(page.locator("html")).toHaveClass(/dark/);
});
