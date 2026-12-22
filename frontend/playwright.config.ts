import { defineConfig, devices } from "@playwright/test";
import { loadRootEnv } from "./scripts/load-env.mjs";

const { frontendPort } = loadRootEnv();
const baseURL = `http://localhost:${frontendPort}`;

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: true,
  use: { baseURL, locale: "vi-VN", trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: { ...devices["Desktop Chrome"], viewport: { width: 1280, height: 800 } } },
    { name: "mobile", use: { ...devices["Pixel 7"], viewport: { width: 375, height: 740 } } },
  ],
  webServer: { command: "pnpm dev", url: baseURL, reuseExistingServer: true },
});
