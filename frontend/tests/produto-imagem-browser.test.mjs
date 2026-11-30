import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";
import { chromium, expect, webkit } from "@playwright/test";

let server;
let chromiumBrowser;
let webkitBrowser;
let baseUrl;

const fixture = `
import React from "react";
import { createRoot } from "react-dom/client";
import { CssBaseline, ThemeProvider } from "@mui/material";
import { createNovexaTheme } from "/src/theme/theme.ts";
import ProdutoForm from "/src/pages/Produtos/ProdutoForm.tsx";
import { buscarProdutoPorId, enviarImagemProduto } from "/src/services/produtoService.ts";
const tema = createNovexaTheme("light");
window.salvarImagemSintetica = async arquivo => {
  const upload = await enviarImagemProduto(42, arquivo);
  const produtoRelido = await buscarProdutoPorId(42);
  return { upload, produtoRelido };
};
createRoot(document.getElementById("root")).render(
  React.createElement(ThemeProvider, { theme: tema },
    React.createElement(CssBaseline),
    React.createElement(ProdutoForm, {
      aberto: true, produto: null, carregandoProduto: false, salvando: false,
      erroExterno: "", onFechar: () => {},
      onSalvar: async (_dados, arquivo) => {
        if (arquivo) window.resultadoSalvamento = await window.salvarImagemSintetica(arquivo);
      }
    })
  )
);`;

const produtosFixture = `
import React from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { CssBaseline, ThemeProvider } from "@mui/material";
import { createNovexaTheme } from "/src/theme/theme.ts";
import Produtos from "/src/pages/Produtos/Produtos.tsx";
const tema = createNovexaTheme("light");
createRoot(document.getElementById("root")).render(
  React.createElement(BrowserRouter, null,
    React.createElement(ThemeProvider, { theme: tema },
      React.createElement(CssBaseline),
      React.createElement(Produtos)
    )
  )
);`;

before(async () => {
    server = await createServer({
        cacheDir: "node_modules/.vite-produto-imagem-browser-tests",
        optimizeDeps: { include: ["react", "react-dom/client"] },
        server: { host: "127.0.0.1", port: 0, hmr: false },
        plugins: [{
            name: "produto-imagem-browser-fixture",
            resolveId(id) {
                if (id === "/produto-imagem-fixture.js") return "\0produto-imagem-fixture.js";
                if (id === "/produtos-retry-fixture.js") return "\0produtos-retry-fixture.js";
            },
            load(id) {
                if (id === "\0produto-imagem-fixture.js") return fixture;
                if (id === "\0produtos-retry-fixture.js") return produtosFixture;
            },
            configureServer(vite) {
                vite.middlewares.use("/__produto-imagem", async (_, res) => {
                    res.setHeader("Content-Type", "text/html");
                    res.end(await vite.transformIndexHtml(
                        "/__produto-imagem",
                        '<meta name="viewport" content="width=device-width, initial-scale=1"><div id="root"></div><script type="module" src="/produto-imagem-fixture.js"></script>',
                    ));
                });
                vite.middlewares.use("/__produtos-com-retry", async (_, res) => {
                    res.setHeader("Content-Type", "text/html");
                    res.end(await vite.transformIndexHtml(
                        "/__produtos-com-retry",
                        '<meta name="viewport" content="width=device-width, initial-scale=1"><div id="root"></div><script type="module" src="/produtos-retry-fixture.js"></script>',
                    ));
                });
            },
        }],
    });
    await server.listen();
    baseUrl = `http://127.0.0.1:${server.httpServer.address().port}`;
    chromiumBrowser = await chromium.launch({ headless: true });
    webkitBrowser = await webkit.launch({ headless: true });
});

after(async () => {
    await chromiumBrowser?.close();
    await webkitBrowser?.close();
    await server?.close();
});

async function abrirFormulario(browser, { forcarFallback = false, webpIndisponivel = false } = {}) {
    const page = await browser.newPage();
    const errosJavaScript = [];
    const requisicoesImagem = [];
    page.on("pageerror", erro => errosJavaScript.push(erro.message));
    await page.addInitScript(() => localStorage.setItem("novexa-auth", JSON.stringify({
        token: "token-sintetico",
        perfil: "ADMIN",
        empresa: { id: 1 },
    })));
    if (forcarFallback) {
        await page.addInitScript(() => Object.defineProperty(window, "createImageBitmap", {
            configurable: true,
            value: undefined,
        }));
    }
    if (webpIndisponivel) {
        await page.addInitScript(() => {
            HTMLCanvasElement.prototype.toBlob = function (callback) {
                callback(new Blob([new Uint8Array([1, 2, 3])], { type: "image/png" }));
            };
        });
    }
    let imagemPersistida = false;
    await page.route("**/*", async route => {
        const requisicao = route.request();
        const url = new URL(requisicao.url());
        if (url.origin === baseUrl) return route.continue();
        if (!["xhr", "fetch"].includes(requisicao.resourceType())) return route.abort("blockedbyclient");

        const cabecalhos = {
            "access-control-allow-origin": "*",
            "access-control-allow-headers": "*",
            "access-control-allow-methods": "*",
        };
        if (requisicao.method() === "OPTIONS") {
            return route.fulfill({ status: 204, headers: cabecalhos });
        }

        if (url.pathname === "/produtos/42/imagem" && requisicao.method() === "POST") {
            requisicoesImagem.push({
                method: requisicao.method(),
                authorization: requisicao.headers().authorization,
                contentType: requisicao.headers()["content-type"],
                body: requisicao.postData() ?? "",
            });
            imagemPersistida = true;
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify({ id: 42, imagemUrl: "https://images.example.invalid/produto/42" }),
            });
        }
        if (url.pathname === "/produtos/42" && requisicao.method() === "GET") {
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify({
                    id: 42,
                    imagemUrl: imagemPersistida ? "https://images.example.invalid/produto/42" : null,
                }),
            });
        }

        const dados = url.pathname === "/produtos/composicao/capacidade"
            ? { habilitado: false }
            : { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 };
        return route.fulfill({
            status: 200,
            headers: cabecalhos,
            contentType: "application/json",
            body: JSON.stringify(dados),
        });
    });
    await page.goto(`${baseUrl}/__produto-imagem`);
    await expect(page.getByRole("dialog", { name: "Novo produto" })).toBeVisible();
    return { page, errosJavaScript, requisicoesImagem };
}

async function criarImagemSintetica(page, tipo) {
    const base64 = await page.evaluate(mime => {
        const canvas = document.createElement("canvas");
        canvas.width = 2;
        canvas.height = 2;
        const contexto = canvas.getContext("2d");
        contexto.fillStyle = "#345678";
        contexto.fillRect(0, 0, 2, 2);
        return canvas.toDataURL(mime).split(",")[1];
    }, tipo);
    return Buffer.from(base64, "base64");
}

async function abrirProdutos(browser, { forcarFallback = false } = {}) {
    const page = await browser.newPage();
    const errosJavaScript = [];
    const chamadas = { criar: 0, atualizar: 0, upload: 0 };
    let produto = null;
    page.on("pageerror", erro => errosJavaScript.push(erro.message));
    await page.addInitScript(() => localStorage.setItem("novexa-auth", JSON.stringify({
        token: "token-sintetico",
        perfil: "ADMIN",
        empresa: { id: 1 },
    })));
    if (forcarFallback) {
        await page.addInitScript(() => Object.defineProperty(window, "createImageBitmap", {
            configurable: true,
            value: undefined,
        }));
    }

    await page.route("**/*", async route => {
        const requisicao = route.request();
        const url = new URL(requisicao.url());
        if (url.origin === baseUrl) return route.continue();
        if (!["xhr", "fetch"].includes(requisicao.resourceType())) return route.abort("blockedbyclient");

        const cabecalhos = {
            "access-control-allow-origin": "*",
            "access-control-allow-headers": "*",
            "access-control-allow-methods": "*",
        };
        if (requisicao.method() === "OPTIONS") {
            return route.fulfill({ status: 204, headers: cabecalhos });
        }
        if (url.pathname === "/produtos/composicao/capacidade") {
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify({ habilitado: false }),
            });
        }
        if (url.pathname === "/produtos" && requisicao.method() === "GET") {
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify({ items: produto ? [produto] : [], page: 0, size: 25, totalItems: produto ? 1 : 0, totalPages: produto ? 1 : 0 }),
            });
        }
        if (url.pathname === "/produtos" && requisicao.method() === "POST") {
            chamadas.criar += 1;
            const dados = JSON.parse(requisicao.postData() ?? "{}");
            produto = {
                id: 42,
                empresaId: 1,
                nome: dados.nome,
                codigoInterno: "42",
                codigoBarras: null,
                descricao: null,
                unidadeMedida: dados.unidadeMedida ?? "UN",
                precoCusto: dados.precoCusto ?? 0,
                precoVenda: dados.precoVenda ?? 10,
                estoqueMinimo: dados.estoqueMinimo ?? 0,
                estoqueAtual: 0,
                controlaEstoque: dados.controlaEstoque ?? true,
                ativo: true,
                composto: false,
                imagemUrl: null,
                fornecedoresAdicionais: [],
            };
            return route.fulfill({
                status: 201,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify(produto),
            });
        }
        if (url.pathname === "/produtos/42" && requisicao.method() === "PUT") {
            chamadas.atualizar += 1;
            const dados = JSON.parse(requisicao.postData() ?? "{}");
            produto = { ...produto, ...dados };
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify(produto),
            });
        }
        if (url.pathname === "/produtos/42/imagem" && requisicao.method() === "POST") {
            chamadas.upload += 1;
            if (chamadas.upload === 1) {
                return route.fulfill({
                    status: 502,
                    headers: cabecalhos,
                    contentType: "application/json",
                    body: JSON.stringify({ message: "Falha temporária no armazenamento de imagens." }),
                });
            }
            produto = { ...produto, imagemUrl: "https://images.example.invalid/produtos/42.webp" };
            return route.fulfill({
                status: 200,
                headers: cabecalhos,
                contentType: "application/json",
                body: JSON.stringify(produto),
            });
        }

        const corpo = url.pathname.endsWith("/kits-dependentes")
            ? []
            : { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 };
        return route.fulfill({
            status: 200,
            headers: cabecalhos,
            contentType: "application/json",
            body: JSON.stringify(corpo),
        });
    });

    await page.goto(`${baseUrl}/__produtos-com-retry`);
    await expect(page.getByRole("button", { name: "Novo produto" })).toBeVisible();
    return { page, chamadas, errosJavaScript };
}

for (const [nome, browser] of [["Chromium", () => chromiumBrowser], ["WebKit", () => webkitBrowser]]) {
    test(`${nome}: JPG/JPEG e PNG mostram prévia e mantêm imagem após upload`, async () => {
        const { page, errosJavaScript, requisicoesImagem } = await abrirFormulario(browser(), { forcarFallback: nome === "WebKit" });
        try {
            const input = page.locator('input[name="imagem"]');
            for (const [nomeArquivo, tipo, imagemTipo] of [
                ["foto.jpg", "image/jpeg", "image/jpeg"],
                ["foto.jpeg", "image/jpeg", "image/jpeg"],
                ["foto-sem-mime.JPG", "", "image/jpeg"],
                ["foto-mime-generico.jpg", "application/octet-stream", "image/jpeg"],
                ["foto-webp-generico.webp", "application/octet-stream", "image/webp"],
                ["foto.png", "image/png", "image/png"],
            ]) {
                await input.setInputFiles({
                    name: nomeArquivo,
                    mimeType: tipo,
                    buffer: await criarImagemSintetica(page, imagemTipo),
                });
                const preview = page.locator('img[alt="Imagem do produto"]');
                await expect(preview).toBeVisible();
                await expect(preview).toHaveJSProperty("naturalWidth", 2);
                await expect(page.getByText(nomeArquivo, { exact: true })).toBeVisible();
            }

            await page.getByLabel("Nome").fill("Produto sintético");
            await page.getByRole("tab", { name: "Preços e estoque" }).click();
            await page.getByLabel("Preço de venda").fill("10,00");
            await page.locator('button[type="submit"]').click();
            await expect.poll(() => page.evaluate(() => Boolean(window.resultadoSalvamento))).toBe(true);
            const resultado = await page.evaluate(() => window.resultadoSalvamento);
            assert.equal(resultado.upload.imagemUrl, "https://images.example.invalid/produto/42");
            assert.equal(resultado.produtoRelido.imagemUrl, resultado.upload.imagemUrl);
            assert.equal(requisicoesImagem.length, 1);
            assert.equal(requisicoesImagem[0].method, "POST");
            assert.equal(requisicoesImagem[0].authorization, "Bearer token-sintetico");
            assert.match(requisicoesImagem[0].contentType, /^multipart\/form-data; boundary=/i);
            assert.match(requisicoesImagem[0].body, /name="arquivo"; filename="foto\.webp"/);
            assert.match(requisicoesImagem[0].body, /Content-Type: image\/webp/);
            assert.deepEqual(errosJavaScript, []);
        } finally {
            await page.close();
        }
    });

    test(`${nome}: fallback mantém o JPG original quando o navegador não codifica WebP`, async () => {
        const { page, errosJavaScript, requisicoesImagem } = await abrirFormulario(browser(), {
            forcarFallback: nome === "WebKit",
            webpIndisponivel: true,
        });
        try {
            const input = page.locator('input[name="imagem"]');
            await input.setInputFiles({
                name: "original.jpg",
                mimeType: "image/jpeg",
                buffer: await criarImagemSintetica(page, "image/jpeg"),
            });
            await expect(page.locator('img[alt="Imagem do produto"]')).toHaveJSProperty("naturalWidth", 2);
            await page.getByLabel("Nome").fill("Produto sintético");
            await page.getByRole("tab", { name: "Preços e estoque" }).click();
            await page.getByLabel("Preço de venda").fill("10,00");
            await page.locator('button[type="submit"]').click();
            await expect.poll(() => page.evaluate(() => Boolean(window.resultadoSalvamento))).toBe(true);

            assert.equal(requisicoesImagem.length, 1);
            assert.match(requisicoesImagem[0].body, /name="arquivo"; filename="original\.jpg"/);
            assert.match(requisicoesImagem[0].body, /Content-Type: image\/jpeg/);
            assert.deepEqual(errosJavaScript, []);
        } finally {
            await page.close();
        }
    });

    test(`${nome}: formato inválido, limite e erro de leitura têm feedback recuperável`, async () => {
        const { page, errosJavaScript } = await abrirFormulario(browser());
        try {
            const input = page.locator('input[name="imagem"]');
            const salvar = page.locator('button[type="submit"]');

            await input.setInputFiles({
                name: "foto.heic",
                mimeType: "image/heic",
                buffer: Buffer.from([1, 2, 3]),
            });
            await expect(page.getByRole("alert")).toContainText("Formato incompatível");
            await expect(salvar).toBeDisabled();

            await input.setInputFiles({
                name: "vazia.jpg",
                mimeType: "image/jpeg",
                buffer: Buffer.alloc(0),
            });
            await expect(page.getByRole("alert")).toContainText("arquivo selecionado está vazio");
            await expect(salvar).toBeDisabled();

            const jpg = await criarImagemSintetica(page, "image/jpeg");
            await input.setInputFiles({ name: "válida.jpg", mimeType: "image/jpeg", buffer: jpg });
            await expect(page.locator('img[alt="Imagem do produto"]')).toHaveJSProperty("naturalWidth", 2);
            await expect(salvar).toBeEnabled();

            await input.setInputFiles({
                name: "corrompida.jpg",
                mimeType: "image/jpeg",
                buffer: Buffer.from([1, 2, 3]),
            });
            await expect(page.getByRole("alert")).toContainText("não pôde ser aberto como imagem");
            await expect(salvar).toBeDisabled();

            await input.setInputFiles({
                name: "grande.png",
                mimeType: "image/png",
                buffer: Buffer.alloc(10 * 1024 * 1024 + 1),
            });
            await expect(page.getByRole("alert")).toContainText("no máximo 10 MB");
            await expect(salvar).toBeDisabled();

            await page.evaluate(() => {
                FileReader.prototype.readAsDataURL = function () {
                    window.setTimeout(() => this.onerror?.(), 0);
                };
            });
            await input.setInputFiles({ name: "falha.jpg", mimeType: "image/jpeg", buffer: jpg });
            await expect(page.getByRole("alert")).toContainText("Não foi possível ler a imagem");
            await expect(salvar).toBeDisabled();
            assert.deepEqual(errosJavaScript, []);
        } finally {
            await page.close();
        }
    });

    test(`${nome}: falha de imagem após cadastro permite retry sem duplicar o produto`, async () => {
        const { page, chamadas, errosJavaScript } = await abrirProdutos(browser(), { forcarFallback: nome === "WebKit" });
        try {
            await page.getByRole("button", { name: "Novo produto" }).click();
            await expect(page.getByRole("dialog", { name: "Novo produto" })).toBeVisible();
            await page.locator('input[name="nome"]').fill("Produto sintético");
            await page.locator('input[name="imagem"]').setInputFiles({
                name: "foto.jpg",
                mimeType: "image/jpeg",
                buffer: await criarImagemSintetica(page, "image/jpeg"),
            });
            await page.getByRole("tab", { name: "Preços e estoque" }).click();
            await page.locator('input[name="precoVenda"]').fill("10,00");

            const salvar = page.getByRole("button", { name: "Cadastrar produto" });
            await salvar.click();
            await expect(page.getByRole("alert")).toContainText("Falha temporária no armazenamento de imagens.");
            await expect(page.getByRole("alert")).toContainText("reenviá-la sem duplicar o cadastro");
            await expect(page.getByText("Produto cadastrado com sucesso.")).toHaveCount(0);
            assert.deepEqual(chamadas, { criar: 1, atualizar: 0, upload: 1 });

            await salvar.click();
            await expect(page.getByText("Produto cadastrado com sucesso.")).toBeVisible();
            assert.deepEqual(chamadas, { criar: 1, atualizar: 1, upload: 2 });
            assert.deepEqual(errosJavaScript, []);
        } finally {
            await page.close();
        }
    });
}
