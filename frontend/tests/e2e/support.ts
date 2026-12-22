import { randomInt, randomUUID } from "node:crypto";
import { expect, type Page, test as base } from "@playwright/test";

export { expect };
export const PASSWORD = "mat-khau-e2e-123";

/**
 * Mỗi test một IP riêng, để rate limit vẫn bật mà các test không chặn nhau. Chỉ làm được ở local:
 * trên Vercel, x-real-ip do Vercel ghi đè.
 */
export const test = base.extend({
  extraHTTPHeaders: async ({}, provide) => {
    await provide({ "x-real-ip": `10.${randomInt(256)}.${randomInt(256)}.${randomInt(256)}` });
  },
});

export const newEmail = () => `e2e-${randomUUID()}@example.com`;

/** Đăng ký qua giao diện thật; xong thì đang ở trang tổng quan. */
export async function signUp(page: Page, email = newEmail()) {
  await page.goto("/register");
  await page.getByLabel("Họ và tên").fill("Nguyễn Văn An");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu", { exact: true }).fill(PASSWORD);
  await page.getByLabel("Xác nhận mật khẩu").fill(PASSWORD);
  await page.getByRole("button", { name: "Tạo tài khoản" }).click();
  // Chờ trang tải xong; lần đầu Next.js dev còn phải biên dịch trang
  await page.waitForURL(/\/dashboard$/);
  return email;
}

export async function logIn(page: Page, email: string, password = PASSWORD) {
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Đăng nhập" }).click();
}
