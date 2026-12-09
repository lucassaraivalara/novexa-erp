import { defineConfig } from "@playwright/test";
import { resolveE2EBaseURL } from "./scripts/e2e-target.mjs";

export default defineConfig({
    testDir: "./e2e",
    timeout: 30_000,
    expect: { timeout: 10_000 },
    fullyParallel: false,
    reporter: process.env.CI ? "dot" : "list",
    use: {
        baseURL: resolveE2EBaseURL(),
        trace: "retain-on-failure",
        screenshot: "only-on-failure",
        video: "retain-on-failure",
    },
});
