import { test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";

test("quantidade respeita unidade comercial e inteiros por padrao", async () => {
    const vite = await createServer({ cacheDir: `${process.env.TEMP}/novexa-pdv-unidade-${process.pid}`, server: { middlewareMode: true }, appType: "custom" });
    try {
        const { unidadeAdmiteQuantidade } = await vite.ssrLoadModule("/src/pages/Vendas/pdv.ts");
        assert.equal(unidadeAdmiteQuantidade("UN", 2000), true);
        assert.equal(unidadeAdmiteQuantidade("UN", 1250), false);
        assert.equal(unidadeAdmiteQuantidade("KG", 1250), true);
        assert.equal(unidadeAdmiteQuantidade("L", 125), true);
        assert.equal(unidadeAdmiteQuantidade("UNIDADE-LEGADA", 1250), false);
        assert.equal(unidadeAdmiteQuantidade("CX", null), false);
    } finally {
        await vite.close();
    }
});
