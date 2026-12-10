import { mkdirSync, writeFileSync } from "node:fs";
import { test, expect } from "@playwright/test";

const produto = {
    id: 42,
    empresaId: 1,
    codigoInterno: "CAF-42",
    codigoBarras: null,
    nome: "Café especial",
    descricao: "Torra média, 500 g",
    unidadeMedida: "UN",
    precoCusto: 12,
    precoVenda: 19.9,
    estoqueAtual: 14,
    estoqueMinimo: 2,
    controlaEstoque: true,
    imagemPath: "empresas/1/produtos/42/cafe.webp",
    imagemUrl: imagemSvg("Café", "#176b5b"),
    ativo: true,
    dataCadastro: "2026-01-01T12:00:00",
    composto: false,
};

function imagemSvg(rotulo, fundo) {
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="360" height="360" viewBox="0 0 360 360"><rect width="360" height="360" rx="28" fill="${fundo}"/><rect x="105" y="60" width="150" height="240" rx="22" fill="#f8f7f0"/><rect x="123" y="82" width="114" height="38" rx="8" fill="#263b35"/><rect x="126" y="160" width="108" height="78" rx="8" fill="#d0a053"/><text x="180" y="205" text-anchor="middle" font-family="Arial" font-size="19" font-weight="700" fill="#263b35">${rotulo}</text></svg>`;
    return `data:image/svg+xml,${encodeURIComponent(svg)}`;
}

async function criarPngSintetico(page, cor) {
    const bytes = await page.evaluate(async corFundo => {
        const canvas = document.createElement("canvas");
        canvas.width = 8;
        canvas.height = 8;
        const contexto = canvas.getContext("2d");
        if (!contexto) throw new Error("Canvas indisponível.");
        contexto.fillStyle = corFundo;
        contexto.fillRect(0, 0, canvas.width, canvas.height);
        const blob = await new Promise(resolve => canvas.toBlob(resolve, "image/png"));
        if (!blob) throw new Error("Não foi possível criar a imagem sintética.");
        return Array.from(new Uint8Array(await blob.arrayBuffer()));
    }, cor);
    return Buffer.from(bytes);
}

const cors = {
    "access-control-allow-origin": "*",
    "access-control-allow-headers": "Authorization, Content-Type",
    "access-control-allow-methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
};

const appBaseUrl = new URL(process.env.E2E_BASE_URL ?? "http://127.0.0.1:5410");

async function preparar(page, tema = "light", totalInicial = 1, exigirGaleria = true, opcoes = {}) {
    let imagens = Array.from({ length: totalInicial }, (_, posicao) => ({
        id: `a${posicao + 1}`,
        url: imagemSvg(["Café", "Lateral", "Verso"][posicao], ["#176b5b", "#5d7053", "#995d42"][posicao]),
        posicao,
        principal: posicao === 0,
        tamanhoBytes: 14000,
    }));
    let uploadSequence = 0;
    let tentativasUpload = 0;
    const requisicoesApi = [];
    page.on("request", request => {
        const url = new URL(request.url());
        if (url.hostname === "localhost" && url.port === "8080" && request.method() !== "OPTIONS") {
            requisicoesApi.push({ metodo: request.method(), caminho: url.pathname });
        }
    });
    await page.addInitScript(({ temaInicial }) => {
        localStorage.setItem("novexa-theme-choice", temaInicial);
        localStorage.setItem("novexa-auth", JSON.stringify({
            token: "synthetic-local-token",
            id: 7,
            nomeUsuario: "Sessão sintética",
            perfil: "ADMIN",
            empresa: { id: 1, razaoSocial: "Empresa sintética", nomeFantasia: "Novexa Teste", ativo: true },
        }));
    }, { temaInicial: tema });
    await page.route("**/*", async route => {
        const request = route.request();
        const url = new URL(request.url());
        const path = url.pathname;
        const method = request.method();
        if (url.hostname === appBaseUrl.hostname && url.port === appBaseUrl.port) return route.continue();
        if (method === "OPTIONS") return route.fulfill({ status: 204, headers: cors });
        if (path === "/produtos" && method === "GET") {
            return route.fulfill({ headers: cors, json: { items: [produto], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        }
        if (path === "/produtos/42/kits-dependentes" && method === "GET") {
            return route.fulfill({ headers: cors, json: [] });
        }
        if (["/produtos/categorias", "/produtos/subcategorias", "/produtos/marcas"].includes(path) && method === "GET") {
            return route.fulfill({ headers: cors, json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 } });
        }
        if (path === "/produtos/composicao/capacidade" && method === "GET") {
            return route.fulfill({ headers: cors, json: { habilitado: false } });
        }
        if (path === "/produtos/42" && method === "GET") {
            return route.fulfill({ headers: cors, json: produto });
        }
        if (path === "/produtos/42/imagens" && method === "GET") {
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        if (path === "/produtos/42/imagens" && method === "POST") {
            tentativasUpload += 1;
            if (opcoes.falharPrimeiroUpload && tentativasUpload === 1) {
                return route.fulfill({ status: 503, headers: cors, json: { message: "Falha sintética de upload." } });
            }
            uploadSequence += 1;
            const imagem = { id: `a${uploadSequence + 1}`, url: imagemSvg(`Foto ${uploadSequence}`, uploadSequence % 2 ? "#5d7053" : "#995d42"), posicao: imagens.length, principal: false, tamanhoBytes: 12000 };
            imagens = [...imagens, imagem];
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        if (path.startsWith("/produtos/42/imagens/") && method === "PUT") {
            tentativasUpload += 1;
            const id = path.split("/").at(-1);
            imagens = imagens.map(imagem => imagem.id === id
                ? { ...imagem, url: imagemSvg("Substituída", "#995d42"), tamanhoBytes: 12000 }
                : imagem);
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        if (path.endsWith("/principal") && method === "PATCH") {
            const id = path.split("/").at(-2);
            imagens = [imagens.find(imagem => imagem.id === id), ...imagens.filter(imagem => imagem.id !== id)]
                .filter(Boolean).map((imagem, posicao) => ({ ...imagem, posicao, principal: posicao === 0 }));
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        if (path.endsWith("/posicao") && method === "PATCH") {
            const id = path.split("/").at(-2);
            const imagem = imagens.find(item => item.id === id);
            const novaPosicao = Number(url.searchParams.get("posicao"));
            const antigaPosicao = imagem.posicao;
            imagens = imagens.map(item => {
                if (item.id === id) return { ...item, posicao: novaPosicao };
                if (antigaPosicao < novaPosicao && item.posicao > antigaPosicao && item.posicao <= novaPosicao) return { ...item, posicao: item.posicao - 1 };
                if (antigaPosicao > novaPosicao && item.posicao >= novaPosicao && item.posicao < antigaPosicao) return { ...item, posicao: item.posicao + 1 };
                return item;
            }).sort((a, b) => a.posicao - b.posicao);
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        if (path.startsWith("/produtos/42/imagens/") && method === "DELETE") {
            const id = path.split("/").at(-1);
            imagens = imagens.filter(imagem => imagem.id !== id).map((imagem, posicao) => ({ ...imagem, posicao, principal: posicao === 0 }));
            return route.fulfill({ headers: cors, json: { produtoId: 42, total: imagens.length, imagens } });
        }
        return route.fulfill({ status: 200, headers: cors, json: [] });
    });
    const inicioLista = Date.now();
    await page.goto("/produtos");
    await expect(page.getByRole("main").getByRole("heading", { name: "Produtos" })).toBeVisible();
    const lista = { duracaoMs: Date.now() - inicioLista, requisicoes: requisicoesApi.slice() };
    const inicioEdicao = Date.now();
    if (opcoes.duplicar) {
        await page.getByRole("button", { name: "Criar novo produto baseado neste" }).click();
    } else {
        await page.getByRole("button", { name: "Editar produto" }).click();
    }
    if (exigirGaleria) {
        await expect(page.getByText("Imagens do produto", { exact: true })).toBeVisible();
    } else {
        await expect(page.getByRole("textbox", { name: "Nome", exact: true })).toHaveValue(produto.nome);
    }
    const edicao = { duracaoMs: Date.now() - inicioEdicao, requisicoes: requisicoesApi.slice(lista.requisicoes.length) };
    return { lista, edicao, tentativasUpload: () => tentativasUpload };
}

test("mede requisicoes da listagem e abertura do produto", async ({ browser }) => {
    test.setTimeout(60_000);
    const baseline = process.env.NOVEXA_PROD_IMG_BASELINE === "1";
    const contexto = await browser.newContext();
    const amostras = [];
    try {
        for (let indice = 0; indice < 5; indice += 1) {
            const page = await contexto.newPage();
            page.setViewportSize({ width: 1440, height: 960 });
            amostras.push(await preparar(page, "light", 1, !baseline));
            await page.close();
        }
    } finally {
        await contexto.close();
    }
    const contar = (medida, etapa, metodo, caminho) => medida[etapa].requisicoes
        .filter(requisicao => requisicao.metodo === metodo && requisicao.caminho === caminho).length;
    for (const medida of amostras) {
        expect(contar(medida, "lista", "GET", "/produtos")).toBe(1);
        expect(contar(medida, "lista", "GET", "/produtos/42/imagens")).toBe(0);
        expect(contar(medida, "edicao", "GET", "/produtos/42")).toBe(1);
        expect(contar(medida, "edicao", "GET", "/produtos/42/imagens")).toBe(baseline ? 0 : 1);
    }
    const mediana = etapa => amostras.map(medida => medida[etapa].duracaoMs).sort((a, b) => a - b)[2];
    mkdirSync("artifacts/prod-img-001", { recursive: true });
    writeFileSync(`artifacts/prod-img-001/requisicoes-${baseline ? "baseline" : "feature"}.json`, JSON.stringify({
        baseCommit: "f2c4c72de573753af09f2974af4ce456de21d4d6",
        implementacao: baseline ? "baseline" : "feature",
        fonte: "Playwright sobre preview de build de producao, com API e imagens sinteticas; cinco navegacoes por amostra",
        amostras,
        medianaDuracaoMs: { lista: mediana("lista"), edicao: mediana("edicao") },
    }, null, 2));
});

test("adiciona até três imagens, promove, ordena e remove a principal", async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 960 });
    await preparar(page);
    const [lateral, verso] = await Promise.all([
        criarPngSintetico(page, "#5d7053"),
        criarPngSintetico(page, "#995d42"),
    ]);
    await page.locator('input[type="file"][multiple]').setInputFiles([
        { name: "lateral.png", mimeType: "image/png", buffer: lateral },
        { name: "verso.png", mimeType: "image/png", buffer: verso },
    ]);
    await expect(page.getByLabel("3 de 3 imagens")).toBeVisible();
    const adicionar = page.getByRole("button", { name: "Adicionar imagem", exact: true });
    await expect(adicionar).toBeDisabled();

    await page.getByRole("button", { name: "Definir imagem 1 como principal" }).press("Enter");
    await expect.poll(async () => decodeURIComponent(await page.getByRole("img", { name: "Imagem principal do produto" }).getAttribute("src"))).toContain("Foto 1");
    await page.getByRole("button", { name: "Mover imagem complementar 2 para cima" }).click();
    await page.getByRole("button", { name: "Remover imagem principal" }).click();
    await expect(page.getByText("A primeira complementar será promovida automaticamente.")).toBeVisible();
    await page.getByRole("dialog").getByRole("button", { name: "Remover", exact: true }).click();
    await expect(page.getByText("Imagem removida. A primeira complementar agora é a principal.")).toBeVisible();
});

test("substitui uma imagem sem alterar a quantidade nem as outras referências", async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 960 });
    await preparar(page, "light", 3);
    await page.locator('input[type="file"]').first().setInputFiles({
        name: "substituta.png",
        mimeType: "image/png",
        buffer: await criarPngSintetico(page, "#995d42"),
    });

    await expect.poll(async () => decodeURIComponent(await page.getByRole("img", { name: "Imagem principal do produto" }).getAttribute("src"))).toContain("Substituída");
    await expect(page.getByLabel("3 de 3 imagens")).toBeVisible();
    await expect(page.getByRole("img", { name: "Imagem complementar 1" })).toHaveAttribute("src", /Lateral/);
});

test("permite repetir somente o upload que falhou", async ({ page }) => {
    page.setViewportSize({ width: 1440, height: 960 });
    const ambiente = await preparar(page, "light", 1, true, { falharPrimeiroUpload: true });
    const [primeira, segunda] = await Promise.all([
        criarPngSintetico(page, "#5d7053"),
        criarPngSintetico(page, "#995d42"),
    ]);
    await page.locator('input[type="file"][multiple]').last().setInputFiles([
        { name: "primeira-falhou.png", mimeType: "image/png", buffer: primeira },
        { name: "segunda-ok.png", mimeType: "image/png", buffer: segunda },
    ]);

    await expect(page.getByRole("button", { name: "Tentar novamente" })).toBeVisible();
    await expect(page.getByLabel("2 de 3 imagens")).toBeVisible();
    await expect.poll(() => ambiente.tentativasUpload()).toBe(2);
    await page.getByRole("button", { name: "Tentar novamente" }).click();
    await expect(page.getByLabel("3 de 3 imagens")).toBeVisible();
    await expect(page.getByRole("button", { name: "Tentar novamente" })).toHaveCount(0);
    expect(ambiente.tentativasUpload()).toBe(3);
});

test("duplicação começa sem imagens do produto de origem", async ({ page }) => {
    const ambiente = await preparar(page, "light", 1, false, { duplicar: true });
    const dialogo = page.getByRole("dialog");
    await expect(dialogo.getByRole("heading", { name: "Duplicar produto" })).toBeVisible();
    await expect(dialogo.getByText("Imagem do produto", { exact: true })).toBeVisible();
    await expect(dialogo.locator("img")).toHaveCount(0);
    expect(ambiente.edicao.requisicoes.some(requisicao => requisicao.caminho === "/produtos/42/imagens")).toBe(false);
});

for (const caso of [
    { nome: "desktop-claro", tema: "light", viewport: { width: 1366, height: 960 } },
    { nome: "desktop-escuro", tema: "dark", viewport: { width: 1366, height: 960 } },
    { nome: "mobile-claro", tema: "light", viewport: { width: 390, height: 844 } },
    { nome: "mobile-escuro", tema: "dark", viewport: { width: 390, height: 844 } },
]) {
    test(`captura ${caso.nome}`, async ({ page }) => {
        test.setTimeout(30_000);
        page.setViewportSize(caso.viewport);
        await preparar(page, caso.tema, 3);
        await page.waitForTimeout(350);
        await page.waitForFunction(() => Array.from(document.images).every(imagem => imagem.complete));
        mkdirSync("artifacts/prod-img-001", { recursive: true });
        const mobile = caso.viewport.width < 600;
        if (mobile) {
            const rodapeGaleria = page.getByText("JPG, JPEG ou PNG até 10 MB; WebP até 2 MB.", { exact: true });
            await rodapeGaleria.scrollIntoViewIfNeeded();
            await rodapeGaleria.evaluate(element => {
                let atual = element.parentElement;
                while (atual && atual.scrollHeight <= atual.clientHeight) atual = atual.parentElement;
                if (atual) atual.scrollTop = Math.max(0, atual.scrollTop - 32);
            });
            await page.waitForTimeout(100);
            await expect(page.getByText("Imagens do produto", { exact: true })).toBeInViewport();
            await expect(page.getByRole("img", { name: "Imagem principal do produto" })).toBeInViewport();
            await expect(page.getByRole("img", { name: "Imagem complementar 2" })).toBeInViewport();
        }
        await page.screenshot({ path: `artifacts/prod-img-001/${caso.nome}.png`, fullPage: !mobile });
    });
}
