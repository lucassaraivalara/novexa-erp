import assert from "node:assert/strict";
import test from "node:test";
import { E2E_PORT_BY_WORKTREE, resolveE2EBaseURL } from "../scripts/e2e-target.mjs";

test("Playwright escolhe a porta exclusiva da worktree", () => {
    assert.deepEqual(E2E_PORT_BY_WORKTREE, {
        integration: 5173,
        codex: 5174,
        argon: 5175,
        copilot: 5176,
    });
    assert.equal(resolveE2EBaseURL("codex", undefined), "http://127.0.0.1:5174");
    assert.equal(resolveE2EBaseURL("argon", undefined), "http://127.0.0.1:5175");
});

test("Playwright aceita override HTTP(S) explícito e rejeita outros protocolos", () => {
    assert.equal(resolveE2EBaseURL("codex", "http://127.0.0.1:7000/"), "http://127.0.0.1:7000");
    assert.equal(resolveE2EBaseURL("codex", "https://test.local/erp"), "https://test.local/erp");
    assert.throws(() => resolveE2EBaseURL("codex", "file:///tmp/app"), /HTTP ou HTTPS/);
});

test("worktree desconhecida exige alvo explícito em vez de usar a porta da integração", () => {
    assert.throws(() => resolveE2EBaseURL("novexa-erp", undefined), /Defina E2E_BASE_URL/);
});
