// The end-to-end tests: the pet shop's server, its fat JAR over a database of its own (e2e/support/server.ts), and the
// web client it serves, built by `pnpm build`, in Chromium. `pnpm e2e`; PETSHOP_E2E_URL points them at a server
// already running instead (its data changes: never the development one).
import { defineConfig, devices } from "@playwright/test"

const CI = !!process.env["CI"]

export default defineConfig({
  testDir: "./e2e",
  testMatch: "**/*.spec.ts",
  globalSetup: "./e2e/support/global-setup.ts",
  workers: 1,
  fullyParallel: false,
  forbidOnly: CI,
  retries: CI ? 1 : 0,
  timeout: 60_000,
  expect: { timeout: 15_000 },
  reporter: [["list"], ["html", { open: "never", outputFolder: "e2e/report" }]],
  outputDir: "e2e/results",
  use: {
    ...devices["Desktop Chrome"],
    viewport: { width: 1440, height: 900 },
    locale: "en-US",
    // the server seeds the data for its own today: the browser's today is the same day
    timezoneId: Intl.DateTimeFormat().resolvedOptions().timeZone,
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
  },
})
