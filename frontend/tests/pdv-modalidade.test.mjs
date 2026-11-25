import { test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";

test("quantidade respeita modalidade sem bloquear produtos legados", async () => {
    const vite = await createServer({ cacheDir: `${process.env.TEMP}/novexa-pdv-modalidade-${process.pid}`, server: { middlewareMode: true }, appType: "custom" });
    try {
        const { modalidadeAdmiteQuantidade } = await vite.ssrLoadModule("/src/pages/Vendas/pdv.ts");
        assert.equal(modalidadeAdmiteQuantidade("INTEIRA", 2000), true);
        assert.equal(modalidadeAdmiteQuantidade("INTEIRA", 1250), false);
        assert.equal(modalidadeAdmiteQuantidade("FRACIONADA", 1250), true);
        assert.equal(modalidadeAdmiteQuantidade(null, 1250), true);
        assert.equal(modalidadeAdmiteQuantidade("INTEIRA", null), false);
    } finally {
        await vite.close();
    }
});
