import { defineConfig, devices } from "@playwright/test";
import { loadRootEnv } from "./scripts/load-env.mjs";

const { frontendPort, backendUrl } = loadRootEnv();
const baseURL = `http://localhost:${frontendPort}`;

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: true,
  // Next.js dev biên dịch từng trang ở lần mở đầu tiên
  timeout: 60_000,
  expect: { timeout: 10_000 },
  // Backend, Next.js dev và database chạy chung máy; nhiều trình duyệt hơn thì nghẽn và test hỏng ngẫu nhiên
  workers: process.env.CI ? undefined : 3,
  use: { baseURL, locale: "vi-VN", trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: { ...devices["Desktop Chrome"], viewport: { width: 1280, height: 800 } } },
    { name: "mobile", use: { ...devices["Pixel 7"], viewport: { width: 375, height: 740 } } },
    // Máy tính bảng chỉ chạy luồng chính, để kiểm tra không ngày một lâu
    { name: "tablet", testMatch: "main-flow.spec.ts", use: { ...devices["Desktop Chrome"], viewport: { width: 768, height: 1024 } } },
  ],
  // Cần PostgreSQL đang chạy: docker compose up -d
  webServer: [
    {
      command: process.platform === "win32" ? ".\\gradlew.bat bootRun" : "./gradlew bootRun",
      cwd: "../backend",
      url: `${backendUrl}/api/v1/auth/csrf`,
      // Bộ lập lịch định kỳ chạy liên tục để test không phải chờ tới phút thứ 5 của giờ
      env: { SPRING_PROFILES_ACTIVE: "local", FINORA_RECURRING_CRON: "*/3 * * * * *" },
      timeout: 120_000,
      reuseExistingServer: true,
    },
    { command: "pnpm dev", url: baseURL, reuseExistingServer: true },
  ],
});
