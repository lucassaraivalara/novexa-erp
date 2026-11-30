import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { createServer } from "vite";

const apiUrl = process.env.NOVEXA_TEST_API_URL;
const productId = Number(process.env.NOVEXA_TEST_PRODUCT_ID);
const token = process.env.NOVEXA_TEST_JWT;
const imagePath = process.env.NOVEXA_TEST_IMAGE_PATH;
const expectedImagePath = process.env.NOVEXA_TEST_EXPECTED_IMAGE_PATH;

if (!apiUrl || !Number.isInteger(productId) || !token || !imagePath || !expectedImagePath) {
    throw new Error("Missing required isolated integration-test configuration.");
}

const sessionStorage = new Map([
    ["novexa-auth", JSON.stringify({ token })],
]);
globalThis.localStorage = {
    getItem: key => sessionStorage.get(key) ?? null,
    setItem: (key, value) => sessionStorage.set(key, String(value)),
    removeItem: key => sessionStorage.delete(key),
};
globalThis.createImageBitmap = async () => ({ width: 1, height: 1, close() {} });
globalThis.document = {
    createElement: () => ({ getContext: () => null }),
};

const vite = await createServer({
    configFile: false,
    root: process.cwd(),
    server: { middlewareMode: true },
});

try {
    const [{ default: api }, produtoService] = await Promise.all([
        vite.ssrLoadModule("/src/services/api.ts"),
        vite.ssrLoadModule("/src/services/produtoService.ts"),
    ]);
    api.defaults.baseURL = apiUrl;

    const file = new Blob([await readFile(imagePath)], { type: "image/jpeg" });
    Object.defineProperty(file, "name", { value: "camera.jpg" });

    const salvo = await produtoService.enviarImagemProduto(productId, file);
    const recarregado = await produtoService.buscarProdutoPorId(productId);

    assert.equal(salvo.id, productId);
    assert.equal(salvo.imagemPath, expectedImagePath);
    assert.equal(recarregado.id, productId);
    assert.equal(recarregado.imagemPath, expectedImagePath);
    assert.equal(recarregado.imagemUrl, "https://api.test/imagens/produtos/teste");
    console.log("HYBRID_FRONTEND_BACKEND_HTTP_PASS");
} catch (error) {
    const status = error?.response?.status ?? error?.code ?? "ERROR";
    console.error(`Hybrid frontend/backend HTTP integration failed (${status}).`);
    process.exitCode = 1;
} finally {
    await vite.close();
}
