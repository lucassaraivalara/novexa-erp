import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { createServer as createHttpServer } from "node:http";
import axios from "axios";
import { createServer } from "vite";

let server;
let produtoService;
let api;
let httpServer;
let request;
const localStorageTeste = new Map();

before(async () => {
    globalThis.localStorage = {
        getItem: chave => localStorageTeste.get(chave) ?? null,
        setItem: (chave, valor) => localStorageTeste.set(chave, String(valor)),
        removeItem: chave => localStorageTeste.delete(chave),
    };
    localStorage.setItem("novexa-auth", JSON.stringify({ token: "jwt-teste" }));
    server = await createServer({ configFile: false, root: process.cwd(), server: { middlewareMode: true } });
    produtoService = await server.ssrLoadModule("/src/services/produtoService.ts");
    api = (await server.ssrLoadModule("/src/services/api.ts")).default;
    httpServer = createHttpServer((req, res) => {
        const chunks = [];
        req.on("data", chunk => chunks.push(chunk));
        req.on("end", () => {
            request = { headers: req.headers, body: Buffer.concat(chunks).toString("latin1") };
            res.writeHead(200, { "Content-Type": "application/json" });
            res.end(JSON.stringify({ id: 42 }));
        });
    });
    await new Promise(resolve => httpServer.listen(0, "127.0.0.1", resolve));
    api.defaults.baseURL = `http://127.0.0.1:${httpServer.address().port}`;
});

after(async () => { await server?.close(); await new Promise(resolve => httpServer?.close(resolve)); });

test("upload envia multipart com nome do campo e JWT no endpoint dedicado", async () => {
    const imagem = new Blob([new Uint8Array([1, 2, 3])], { type: "image/webp" });
    Object.defineProperty(imagem, "name", { value: "foto.webp" });
    const resposta = await produtoService.enviarImagemProduto(42, imagem);

    assert.equal(resposta.id, 42);
    assert.equal(request.headers.authorization, "Bearer jwt-teste");
    assert.match(request.headers["content-type"], /^multipart\/form-data; boundary=/i);
    assert.match(request.body, /name="arquivo"; filename="foto.webp"/);
    assert.match(request.body, /Content-Type: image\/webp/);
});

test("converte imagens comuns para WebP antes do multipart", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    globalThis.createImageBitmap = async () => ({ width: 2, height: 2, close() {} });
    globalThis.document = { createElement: () => ({
        width: 0, height: 0,
        getContext: () => ({ drawImage() {} }),
        toBlob: callback => callback(new Blob([new Uint8Array([1, 2, 3])], { type: "image/webp" })),
    }) };
    try {
        const imagem = new Blob([new Uint8Array([9])], { type: "image/png" });
        Object.defineProperty(imagem, "name", { value: "produto.png" });
        await produtoService.enviarImagemProduto(42, imagem);
        assert.match(request.body, /name="arquivo"; filename="produto.webp"/);
        assert.match(request.body, /Content-Type: image\/webp/);
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
    }
});

test("mensagem mostra status HTTP e não diz que a API caiu quando o navegador não recebeu resposta", () => {
    const erroHttp = new axios.AxiosError("Request failed", "ERR_BAD_RESPONSE", {}, null,
        { status: 413, data: "A imagem deve ter no máximo 2 MB." });
    assert.equal(produtoService.obterMensagemDaApi(erroHttp, "Falha no upload."), "A imagem deve ter no máximo 2 MB.");

    const erroRede = new axios.AxiosError("Network Error", "ERR_NETWORK", {});
    const mensagem = produtoService.obterMensagemDaApi(erroRede, "Falha no upload.");
    assert.match(mensagem, /conexão, o CORS e o proxy/i);
    assert.doesNotMatch(mensagem, /API está em execução/i);

    const timeout = new axios.AxiosError("timeout", "ECONNABORTED", {});
    assert.match(produtoService.obterMensagemDaApi(timeout, "Falha no upload."), /expirou/i);
});
