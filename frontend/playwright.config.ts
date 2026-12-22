import { defineConfig, devices } from "@playwright/test";
import { loadRootEnv } from "./scripts/load-env.mjs";

const { frontendPort, backendUrl } = loadRootEnv();
const baseURL = `http://localhost:${frontendPort}`;

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: true,
  use: { baseURL, locale: "vi-VN", trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: { ...devices["Desktop Chrome"], viewport: { width: 1280, height: 800 } } },
    { name: "mobile", use: { ...devices["Pixel 7"], viewport: { width: 375, height: 740 } } },
  ],
  // Cần PostgreSQL đang chạy: docker compose up -d
  webServer: [
    {
      command: process.platform === "win32" ? ".\\gradlew.bat bootRun" : "./gradlew bootRun",
      cwd: "../backend",
      url: `${backendUrl}/api/v1/auth/csrf`,
      env: { SPRING_PROFILES_ACTIVE: "local,spike" },
      timeout: 120_000,
      reuseExistingServer: true,
    },
    { command: "pnpm dev", url: baseURL, reuseExistingServer: true },
  ],
});
