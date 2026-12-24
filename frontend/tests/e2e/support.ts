import { randomInt, randomUUID } from "node:crypto";
import { expect, type Page, test as base } from "@playwright/test";

export { expect };
export const PASSWORD = "mat-khau-e2e-123";

/** Trang mở ở cỡ màn hình này không được phải cuộn ngang. */
export const noOverflow = async (page: Page) =>
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth), page.url()).toBeLessThanOrEqual(0);

/**
 * Mỗi test một IP riêng, để rate limit vẫn bật mà các test không chặn nhau. Chỉ làm được ở local:
 * trên Vercel, x-real-ip do Vercel ghi đè. Trang nào bị Content-Security-Policy chặn thứ gì thì test hỏng.
 */
export const test = base.extend({
  extraHTTPHeaders: async ({}, provide) => {
    await provide({ "x-real-ip": `10.${randomInt(256)}.${randomInt(256)}.${randomInt(256)}` });
  },
  page: async ({ page }, provide) => {
    const blocked: string[] = [];
    page.on("console", (message) => {
      if (/content security policy/i.test(message.text())) blocked.push(message.text());
    });
    await provide(page);
    expect(blocked).toEqual([]);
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

/** Tạo dữ liệu bằng API cho nhanh; form đã có test riêng. */
export async function call<T>(page: Page, method: string, path: string, data?: object): Promise<T> {
  if (!(await page.context().cookies()).some(({ name }) => name === "XSRF-TOKEN")) await page.request.get("/api/v1/auth/csrf");
  const token = (await page.context().cookies()).find(({ name }) => name === "XSRF-TOKEN")?.value ?? "";
  const response = await page.request.fetch(`/api/v1${path}`, { method, data, headers: { "X-XSRF-TOKEN": token } });
  expect(response.ok(), `${method} ${path}: ${await response.text()}`).toBe(true);
  return response.json();
}

const mailpit = `http://localhost:${process.env.MAILPIT_UI_PORT ?? 8025}/api/v1`;

/** Chờ thư gửi tới địa chỉ này trong Mailpit rồi trả về nội dung chữ. */
export async function readMail(page: Page, email: string): Promise<string> {
  let id: string | undefined;
  await expect(async () => {
    const found = await page.request.get(`${mailpit}/search`, { params: { query: `to:"${email}"` } });
    id = (await found.json()).messages[0]?.ID;
    expect(id, `chưa có thư gửi tới ${email}`).toBeTruthy();
    // Chạy nhiều trình duyệt cùng lúc, máy chậm có khi mất hơn 15 giây
  }).toPass({ timeout: 30_000 });
  return (await (await page.request.get(`${mailpit}/message/${id}`)).json()).Text;
}
