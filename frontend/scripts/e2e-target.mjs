import path from "node:path";
import { fileURLToPath } from "node:url";

export const E2E_PORT_BY_WORKTREE = Object.freeze({
    integration: 5173,
    codex: 5174,
    argon: 5175,
    copilot: 5176,
});

const frontendDirectory = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const currentWorktree = path.basename(path.dirname(frontendDirectory));

export function resolveE2EBaseURL(worktreeName = currentWorktree, override = process.env.E2E_BASE_URL) {
    if (override) {
        const url = new URL(override);
        if (url.protocol !== "http:" && url.protocol !== "https:") {
            throw new Error("E2E_BASE_URL deve usar HTTP ou HTTPS.");
        }
        return url.toString().replace(/\/$/, "");
    }

    const port = E2E_PORT_BY_WORKTREE[worktreeName];
    if (!port) {
        throw new Error(`Worktree '${worktreeName}' sem porta E2E isolada. Defina E2E_BASE_URL explicitamente.`);
    }
    return `http://127.0.0.1:${port}`;
}
