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
let requestCount = 0;
let responseStatus = 200;
let responseData = { id: 42, imagemUrl: "https://images.example.invalid/produto/42" };
const localStorageTeste = new Map();

function arquivoImagem(bytes, name, type) {
    const arquivo = new Blob([bytes], { type });
    Object.defineProperty(arquivo, "name", { value: name });
    return arquivo;
}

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
            requestCount += 1;
            request = { headers: req.headers, body: Buffer.concat(chunks).toString("latin1") };
            res.writeHead(responseStatus, { "Content-Type": "application/json" });
            res.end(JSON.stringify(responseData));
        });
    });
    await new Promise(resolve => httpServer.listen(0, "127.0.0.1", resolve));
    api.defaults.baseURL = `http://127.0.0.1:${httpServer.address().port}`;
});

after(async () => { await server?.close(); await new Promise(resolve => httpServer?.close(resolve)); });

test("upload envia multipart com nome do campo e JWT no endpoint dedicado", async () => {
    const imagem = arquivoImagem(new Uint8Array([1, 2, 3]), "foto.webp", "image/webp");
    const resposta = await produtoService.enviarImagemProduto(42, imagem);

    assert.equal(resposta.id, 42);
    assert.equal(resposta.imagemUrl, responseData.imagemUrl);
    assert.equal(request.headers.authorization, "Bearer jwt-teste");
    assert.match(request.headers["content-type"], /^multipart\/form-data; boundary=/i);
    assert.match(request.body, /name="arquivo"; filename="foto.webp"/);
    assert.match(request.body, /Content-Type: image\/webp/);
});

test("converte PNG, JPG e JPEG válidos para WebP, inclusive com MIME vazio ou genérico", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    globalThis.createImageBitmap = async () => ({ width: 2, height: 2, close() {} });
    globalThis.document = { createElement: () => ({
        width: 0, height: 0,
        getContext: () => ({ drawImage() {} }),
        toBlob: callback => callback(new Blob([new Uint8Array([1, 2, 3])], { type: "image/webp" })),
    }) };
    try {
        for (const [name, type] of [
            ["produto.png", "image/png"],
            ["produto.jpg", "image/jpeg"],
            ["produto.jpeg", "image/jpeg"],
            ["produto-chrome.JPG", ""],
            ["produto-generico.jpg", "application/octet-stream"],
        ]) {
            await produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array([9]), name, type));
            assert.match(request.body, /name="arquivo"; filename="produto(?:-chrome|-generico)?\.webp"/);
            assert.match(request.body, /Content-Type: image\/webp/);
        }
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
    }
});

test("arquivo vazio, MIME incompatível, nome sem extensão e limites de entrada são rejeitados antes da requisição", async () => {
    const antes = requestCount;
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array([1]), "produto.heic", "image/heic")),
        /Formato incompatível/,
    );
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array([1]), "produto.jpg", "image/heic")),
        /Formato incompatível/,
    );
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array([1]), "jpg", "")),
        /Formato incompatível/,
    );
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array(0), "vazio.jpg", "image/jpeg")),
        /arquivo selecionado está vazio/i,
    );
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array(10 * 1024 * 1024 + 1), "produto.jpg", "image/jpeg")),
        /no máximo 10 MB/,
    );
    await assert.rejects(
        produtoService.enviarImagemProduto(42, arquivoImagem(new Uint8Array(2 * 1024 * 1024 + 1), "produto.webp", "image/webp")),
        /WebP deve ter no máximo 2 MB/,
    );
    assert.equal(requestCount, antes);
});

test("WebP com MIME genérico preserva bytes e força o Content-Type correto no multipart", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    globalThis.createImageBitmap = async () => { throw new Error("não deve recomprimir WebP válido"); };
    if (documentAnterior === undefined) delete globalThis.document;
    try {
        await produtoService.enviarImagemProduto(
            42,
            arquivoImagem(Buffer.from("RIFF0000WEBP", "ascii"), "produto.webp", "application/octet-stream"),
        );
        assert.match(request.body, /name="arquivo"; filename="produto\.webp"/);
        assert.match(request.body, /Content-Type: image\/webp/);
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior !== undefined) globalThis.document = documentAnterior;
    }
});

test("usa o original JPG quando a conversão WebP excede o limite final", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    globalThis.createImageBitmap = async () => ({ width: 2, height: 2, close() {} });
    globalThis.document = { createElement: () => ({
        width: 0,
        height: 0,
        getContext: () => ({ drawImage() {} }),
        toBlob: callback => callback(new Blob([new Uint8Array(2 * 1024 * 1024 + 1)], { type: "image/webp" })),
    }) };
    try {
        await produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.jpg", "image/jpeg"));
        assert.match(request.body, /name="arquivo"; filename="produto\.jpg"/);
        assert.match(request.body, /Content-Type: image\/jpeg/);
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
    }
});

test("sem codificador WebP envia JPG original acima de 2 MB ao backend, até 10 MB", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    const bytesOriginais = new Uint8Array(2 * 1024 * 1024 + 1).fill(0x7f);
    globalThis.createImageBitmap = async () => ({ width: 2, height: 2, close() {} });
    globalThis.document = { createElement: () => ({
        width: 0,
        height: 0,
        getContext: () => null,
    }) };
    try {
        await produtoService.enviarImagemProduto(42, arquivoImagem(bytesOriginais, "original.jpg", "image/jpeg"));
        assert.match(request.body, /name="arquivo"; filename="original\.jpg"/);
        assert.match(request.body, /Content-Type: image\/jpeg/);
        assert.ok(request.body.length > 2 * 1024 * 1024);
        assert.ok(request.body.includes(String.fromCharCode(0x7f).repeat(100)));
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
    }
});

test("MIME vazio no Windows permite fallback PNG original sem alterar o arquivo", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    globalThis.createImageBitmap = async () => ({ width: 2, height: 2, close() {} });
    globalThis.document = { createElement: () => ({
        width: 0,
        height: 0,
        getContext: () => null,
    }) };
    try {
        await produtoService.enviarImagemProduto(42, arquivoImagem([9, 8, 7], "original.png", ""));
        assert.match(request.body, /name="arquivo"; filename="original\.png"/);
        assert.match(request.body, /Content-Type: application\/octet-stream/);
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
    }
});

test("pré-visualização retorna data URL e apresenta falha de leitura local", async () => {
    const readerAnterior = globalThis.FileReader;
    const imagemAnterior = globalThis.Image;
    const dataUrl = "data:image/jpeg;base64,c3ludGhldGlj";
    class LeitorSimulado {
        result = null;
        onload = null;
        onerror = null;
        onabort = null;
        readAsDataURL() {
            this.result = dataUrl;
            this.onload?.();
        }
    }
    class ImagemSimulada {
        naturalWidth = 2;
        naturalHeight = 2;
        onload = null;
        onerror = null;
        set src(valor) {
            this.valor = valor;
            this.onload?.();
        }
    }
    globalThis.FileReader = LeitorSimulado;
    globalThis.Image = ImagemSimulada;
    try {
        assert.equal(await produtoService.lerImagemParaPreview(arquivoImagem([1], "produto.jpg", "image/jpeg")), dataUrl);
        LeitorSimulado.prototype.readAsDataURL = function () { this.onerror?.(); };
        await assert.rejects(
            produtoService.lerImagemParaPreview(arquivoImagem([1], "produto.jpg", "image/jpeg")),
            /Não foi possível ler a imagem selecionada/,
        );
    } finally {
        if (readerAnterior === undefined) delete globalThis.FileReader;
        else globalThis.FileReader = readerAnterior;
        if (imagemAnterior === undefined) delete globalThis.Image;
        else globalThis.Image = imagemAnterior;
    }
});

test("fallback HTMLImageElement decodifica quando createImageBitmap falha", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const documentAnterior = globalThis.document;
    const criarUrlAnterior = URL.createObjectURL;
    const revogarUrlAnterior = URL.revokeObjectURL;
    const imagemAnterior = globalThis.Image;
    let urlRevogada = false;
    globalThis.createImageBitmap = async () => { throw new Error("decoder indisponível"); };
    URL.createObjectURL = () => "blob:imagem-sintetica";
    URL.revokeObjectURL = () => { urlRevogada = true; };
    globalThis.Image = class {
        naturalWidth = 2;
        naturalHeight = 2;
        onload = null;
        onerror = null;
        set src(valor) {
            this.valor = valor;
            this.onload?.();
        }
    };
    globalThis.document = { createElement: () => ({
        width: 0, height: 0,
        getContext: () => ({ drawImage() {} }),
        toBlob: callback => callback(new Blob([new Uint8Array([1])], { type: "image/webp" })),
    }) };
    try {
        await produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.jpg", "image/jpeg"));
        assert.match(request.body, /Content-Type: image\/webp/);
        assert.equal(urlRevogada, true);
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (documentAnterior === undefined) delete globalThis.document;
        else globalThis.document = documentAnterior;
        URL.createObjectURL = criarUrlAnterior;
        URL.revokeObjectURL = revogarUrlAnterior;
        if (imagemAnterior === undefined) delete globalThis.Image;
        else globalThis.Image = imagemAnterior;
    }
});

test("upload retorna o produto persistido e uma consulta seguinte mantém imagemUrl", async () => {
    responseStatus = 200;
    responseData = { id: 42, imagemUrl: "https://images.example.invalid/produto/42-atualizada" };
    try {
        const upload = await produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.webp", "image/webp"));
        const aposAtualizar = await produtoService.buscarProdutoPorId(42);
        assert.equal(upload.imagemUrl, responseData.imagemUrl);
        assert.equal(aposAtualizar.imagemUrl, responseData.imagemUrl);
    } finally {
        responseData = { id: 42, imagemUrl: "https://images.example.invalid/produto/42" };
    }
});

test("HTTP de upload preserva mensagem do backend e usa timeout limitado", async () => {
    responseStatus = 413;
    responseData = { message: "A imagem deve ter no máximo 2 MB." };
    try {
        await assert.rejects(
            produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.webp", "image/webp")),
            erro => {
                assert.equal(produtoService.obterMensagemFalhaUploadImagem(erro, "Falha no upload."), responseData.message);
                return true;
            },
        );
    } finally {
        responseStatus = 200;
        responseData = { id: 42, imagemUrl: "https://images.example.invalid/produto/42" };
    }

    const adapterAnterior = api.defaults.adapter;
    let configCapturada;
    api.defaults.adapter = async config => {
        configCapturada = config;
        throw new axios.AxiosError("timeout", "ECONNABORTED", config);
    };
    try {
        await assert.rejects(
            produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.webp", "image/webp")),
            erro => {
                assert.equal(configCapturada.timeout, 60_000);
                assert.match(produtoService.obterMensagemFalhaUploadImagem(erro, "Falha no upload."), /expirou/i);
                return true;
            },
        );
    } finally {
        api.defaults.adapter = adapterAnterior;
    }
});

test("mensagem de rede/CORS não expõe o erro Axios bruto", () => {
    const erroHttp = new axios.AxiosError("Request failed", "ERR_BAD_RESPONSE", {}, null,
        { status: 413, data: "A imagem deve ter no máximo 2 MB." });
    assert.equal(produtoService.obterMensagemFalhaUploadImagem(erroHttp, "Falha no upload."), "A imagem deve ter no máximo 2 MB.");

    const erroRede = new axios.AxiosError("Network Error", "ERR_NETWORK", {});
    const mensagem = produtoService.obterMensagemFalhaUploadImagem(erroRede, "Falha no upload.");
    assert.match(mensagem, /conexão, o CORS e o proxy/i);
    assert.doesNotMatch(mensagem, /API está em execução/i);

    const timeout = new axios.AxiosError("timeout", "ETIMEDOUT", {});
    assert.match(produtoService.obterMensagemFalhaUploadImagem(timeout, "Falha no upload."), /expirou/i);
});

test("falha local de conversão não é reduzida à mensagem genérica", async () => {
    const bitmapAnterior = globalThis.createImageBitmap;
    const imagemAnterior = globalThis.Image;
    globalThis.createImageBitmap = async () => { throw new Error("decoder indisponível"); };
    globalThis.Image = class {
        onload = null;
        onerror = null;
        set src(_valor) { this.onerror?.(); }
    };
    try {
        await assert.rejects(
            produtoService.enviarImagemProduto(42, arquivoImagem([1], "produto.jpg", "image/jpeg")),
            erro => {
                assert.match(produtoService.obterMensagemFalhaUploadImagem(erro, "não foi possível concluir a operação."), /pôde ser aberto como imagem/i);
                return true;
            },
        );
    } finally {
        globalThis.createImageBitmap = bitmapAnterior;
        if (imagemAnterior === undefined) delete globalThis.Image;
        else globalThis.Image = imagemAnterior;
    }
});
