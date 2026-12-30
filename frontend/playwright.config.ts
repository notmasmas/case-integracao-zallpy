import { defineConfig, devices } from "@playwright/test";
import { e2eApiUrl } from "./tests/e2e/support/mockApi";

const appPort = 5199;

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL: `http://127.0.0.1:${appPort}`,
    locale: "pt-BR",
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  webServer: {
    command: `npm run dev -- --host 127.0.0.1 --port ${appPort} --strictPort`,
    url: `http://127.0.0.1:${appPort}`,
    // A server started by hand would not carry VITE_API_URL, so always start a fresh one.
    reuseExistingServer: false,
    env: { VITE_API_URL: e2eApiUrl },
  },
});
