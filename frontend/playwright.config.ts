import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  workers: 1,
  reporter: 'list',
  globalTeardown: './e2e/global-teardown.ts',
  use: {
    baseURL: 'http://127.0.0.1:5173',
    channel: process.env.PLAYWRIGHT_BROWSER_CHANNEL === 'chrome' ? 'chrome' : undefined,
    trace: 'retain-on-failure',
  },
  webServer: [
    {
      name: 'Account API',
      command: 'sh ./e2e/start-e2e-backend.sh',
      cwd: '.',
      url: 'http://127.0.0.1:8080/accounts',
      timeout: 180_000,
      reuseExistingServer: false,
      stdout: 'pipe',
      env: {
        SPRING_PROFILES_ACTIVE: 'e2e',
        E2E_DB_URL: 'jdbc:mysql://127.0.0.1:3308/tick_e2e',
        E2E_DB_USERNAME: 'tick_e2e',
        E2E_DB_PASSWORD: 'tick-e2e-local',
      },
    },
    {
      name: 'Frontend',
      command: 'npm run dev -- --host 127.0.0.1 --port 5173 --strictPort',
      cwd: '.',
      url: 'http://127.0.0.1:5173',
      timeout: 60_000,
      reuseExistingServer: false,
      env: {
        VITE_DEMO_OWNER_ID: '810001',
      },
    },
  ],
});
