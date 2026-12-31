import { defineConfig } from "@playwright/test";

const testApi = "http://127.0.0.1:18080";
const baseURL = "http://127.0.0.1:15174";

export default defineConfig({
  testDir: "./e2e",
  workers: 1,
  use: {
    baseURL,
    browserName: "chromium",
    launchOptions: { args: ["--use-fake-device-for-media-stream", "--use-fake-ui-for-media-stream"] },
  },
  webServer: {
    command: "npm run dev -- --host 127.0.0.1 --port 15174 --strictPort",
    url: baseURL,
    env: { ENGTEACH_DEV_API: testApi, VITE_API_BASE_URL: "", VITE_PILOT_PROFILE_IMPORT: "true" },
    reuseExistingServer: false,
  },
});
