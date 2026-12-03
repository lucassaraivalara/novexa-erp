import { spawn } from "node:child_process";
import { mkdtemp, readdir, rm } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const frontendRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const testDirectory = path.join(frontendRoot, "tests");
const testFiles = (await readdir(testDirectory))
    .filter((name) => name.endsWith(".test.mjs"))
    .sort()
    .map((name) => path.join("tests", name));

if (testFiles.length === 0) {
    throw new Error(`Nenhum teste *.test.mjs encontrado em ${testDirectory}`);
}

const cacheRoot = await mkdtemp(path.join(os.tmpdir(), "novexa-frontend-tests-"));
let exitCode = 1;

try {
    exitCode = await new Promise((resolve, reject) => {
        const runner = spawn(process.execPath, ["--test", "--test-concurrency=2", ...testFiles], {
            cwd: frontendRoot,
            env: { ...process.env, NOVEXA_TEST_CACHE_DIR: cacheRoot },
            stdio: "inherit",
            windowsHide: true,
        });
        runner.once("error", reject);
        runner.once("exit", (code, signal) => resolve(code ?? (signal ? 1 : 0)));
    });
} finally {
    await rm(cacheRoot, { recursive: true, force: true });
}

process.exitCode = exitCode;
