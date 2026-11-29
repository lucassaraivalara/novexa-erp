import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";

test("Vercel reescreve rotas internas para o shell React", async () => {
    const config = JSON.parse(await readFile(new URL("../vercel.json", import.meta.url), "utf8"));

    assert.ok(config.rewrites?.some(({ source, destination }) =>
        source === "/(.*)" && destination === "/index.html"));
});
