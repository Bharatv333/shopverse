import { defineConfig, devices } from '@playwright/test';

// End-to-end tests: a real browser clicks through the real app.
// The backend (product-service on 8081 + MySQL + gateway on 8080) must already be running.
export default defineConfig({
  testDir: './e2e',
  timeout: 30_000,
  retries: process.env['CI'] ? 2 : 0,
  use: {
    baseURL: 'http://localhost:4200',
    trace: 'retain-on-failure',          // if a test fails, keep a step-by-step recording to look at
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npm start',                // starts "ng serve" for you...
    url: 'http://localhost:4200',
    reuseExistingServer: true,           // ...unless it is already running
    timeout: 120_000,
  },
});