import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";
import { chromium, expect } from "@playwright/test";
import { mkdir } from "node:fs/promises";
import { resolve } from "node:path";

let server;
let browser;
let base;

before(async () => {
    server = await createServer({ cacheDir: "node_modules/.vite-loja-ui-tests", optimizeDeps: { include: ["@mui/icons-material/LinkRounded", "@mui/icons-material/StorefrontOutlined", "@mui/icons-material/WarningAmberRounded", "@mui/icons-material/Inventory2Outlined"] }, server: { host: "127.0.0.1", port: 0, hmr: false }, define: { "import.meta.env.VITE_API_URL": JSON.stringify("http://localhost:8080") } });
    await server.listen();
    base = `http://127.0.0.1:${server.httpServer.address().port}`;
    browser = await chromium.launch();
});

after(async () => {
    await browser?.close();
    await server?.close();
});

async function pageFor(t, autenticado = true, viewport = { width: 1280, height: 800 }) {
    const page = await browser.newPage({ viewport });
    t.after(() => page.close());
    if (autenticado) {
        await page.addInitScript(() => {
            localStorage.setItem("novexa-auth", JSON.stringify({
                token: "fixture",
                perfil: "ADMIN",
                nomeUsuario: "Usuária de teste",
                empresa: { id: 1, nomeFantasia: "Empresa sintética" },
            }));
        });
    }
    return page;
}

function loja(id, nome, ativo = true) {
    return {
        id,
        publicId: `00000000-0000-4000-8000-${String(id).padStart(12, "0")}`,
        tipoIntegracao: "SITE_LOJA",
        nome,
        ativo,
        dataCadastro: "2026-01-01T10:00:00",
        dataAtualizacao: "2026-01-01T10:00:00",
    };
}

test("lista lojas pela navegação e respeita os metadados de paginação da API", async (t) => {
    const page = await pageFor(t);
    const requisicoes = [];

    await page.route("http://localhost:8080/**", async (route) => {
        const url = new URL(route.request().url());
        if (url.pathname !== "/lojas-virtuais") return route.fulfill({ json: {} });

        const pagina = Number(url.searchParams.get("page"));
        requisicoes.push({
            pagina,
            tamanho: Number(url.searchParams.get("size")),
            ordenacao: url.searchParams.get("sort"),
            autorizacao: route.request().headers().authorization,
        });
        return route.fulfill({
            json: {
                items: [loja(pagina + 1, pagina === 0 ? "Mercado Central" : "Loja da Praia", pagina === 0)],
                page: pagina,
                size: 25,
                totalItems: 26,
                totalPages: 2,
            },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByRole("main").getByRole("heading", { name: "Minha Loja Virtual" })).toBeVisible();
    await expect(page.getByRole("cell", { name: "Mercado Central" })).toBeVisible();
    await expect(page.getByText("Site-Loja", { exact: true })).toBeVisible();
    await expect(page.getByRole("cell", { name: "Ativa", exact: true })).toBeVisible();
    await expect(page.getByText("1–25 de 26")).toBeVisible();
    assert.deepEqual(requisicoes[0], {
        pagina: 0,
        tamanho: 25,
        ordenacao: "nome,asc",
        autorizacao: "Bearer fixture",
    });

    await page.getByRole("button", { name: "Próxima página" }).click();
    await expect(page.getByRole("cell", { name: "Loja da Praia" })).toBeVisible();
    assert.equal(requisicoes.at(-1)?.pagina, 1);
    assert.equal(requisicoes.at(-1)?.tamanho, 25);
    await expect(page.getByRole("cell", { name: "Inativa" })).toBeVisible();

    await page.getByRole("button", { name: "Cadastros", exact: true }).click();
    const itemMenu = page.getByRole("link", { name: "Minha Loja Virtual" });
    await expect(itemMenu).toHaveAttribute("aria-current", "page");
});

test("exibe estado vazio quando a API retorna zero lojas", async (t) => {
    const page = await pageFor(t);
    await page.route("http://localhost:8080/**", (route) => route.fulfill({
        json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 },
    }));

    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByText("Nenhuma loja cadastrada")).toBeVisible();
});

test("mostra erro recuperável e repete a consulta", async (t) => {
    const page = await pageFor(t);
    let chamadas = 0;
    await page.route("http://localhost:8080/**", (route) => {
        if (new URL(route.request().url()).pathname !== "/lojas-virtuais") {
            return route.fulfill({ json: [] });
        }
        chamadas += 1;
        if (chamadas === 1) {
            return route.fulfill({ status: 503, json: { detail: "Serviço temporariamente indisponível." } });
        }
        return route.fulfill({
            json: { items: [loja(1, "Loja recuperada")], page: 0, size: 25, totalItems: 1, totalPages: 1 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByRole("alert")).toContainText("Serviço temporariamente indisponível.");
    await page.getByRole("button", { name: "Tentar novamente" }).click();
    await expect(page.getByRole("cell", { name: "Loja recuperada" })).toBeVisible();
    assert.equal(chamadas, 2);
});

test("protege a rota sem sessão", async (t) => {
    const page = await pageFor(t, false);
    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByRole("heading", { name: "Acesso ao sistema" })).toBeVisible();
    assert.equal(new URL(page.url()).pathname, "/login");
});

test("valida e cadastra uma loja pelo contrato administrativo", async (t) => {
    const page = await pageFor(t);
    const chamadas = [];
    const novaLoja = loja(3, "Loja Norte");
    let lojas = [];
    await page.route("http://localhost:8080/**", async (route) => {
        const request = route.request();
        const url = new URL(request.url());
        if (url.pathname !== "/lojas-virtuais") return route.fulfill({ json: {} });
        if (request.method() === "POST") {
            chamadas.push({ method: request.method(), path: url.pathname, body: request.postDataJSON() });
            lojas = [novaLoja];
            return route.fulfill({ status: 201, json: novaLoja });
        }
        return route.fulfill({
            json: { items: lojas, page: 0, size: 25, totalItems: lojas.length, totalPages: lojas.length ? 1 : 0 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByText("Nenhuma loja cadastrada")).toBeVisible();
    await page.getByRole("button", { name: "Adicionar loja virtual", exact: true }).first().click();
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByText("O identificador público será gerado pelo ERP ao salvar.")).toBeVisible();
    await dialog.getByRole("button", { name: "Adicionar loja virtual" }).click();
    await expect(dialog.getByRole("alert").filter({ hasText: "Informe um nome com até 120 caracteres." })).toBeVisible();
    assert.equal(chamadas.some((chamada) => chamada.method === "POST"), false);

    await dialog.getByRole("textbox", { name: "Nome da loja" }).fill("  Loja Norte  ");
    await dialog.getByRole("button", { name: "Adicionar loja virtual" }).click();
    await expect(page.getByRole("cell", { name: "Loja Norte" })).toBeVisible();
    await expect(page.getByRole("alert")).toContainText("Loja cadastrada.");
    assert.deepEqual(chamadas.find((chamada) => chamada.method === "POST"), {
        method: "POST",
        path: "/lojas-virtuais",
        body: { nome: "Loja Norte", tipoIntegracao: "SITE_LOJA" },
    });
});

test("edita nome sem permitir alteração do UUID público", async (t) => {
    const page = await pageFor(t);
    let registro = loja(4, "Loja Antiga");
    const chamadas = [];
    await page.route("http://localhost:8080/**", async (route) => {
        const request = route.request();
        const url = new URL(request.url());
        if (url.pathname === "/lojas-virtuais/4" && request.method() === "PUT") {
            chamadas.push({ method: request.method(), body: request.postDataJSON() });
            registro = { ...registro, nome: "Loja Atualizada" };
            return route.fulfill({ json: registro });
        }
        return route.fulfill({
            json: { items: [registro], page: 0, size: 25, totalItems: 1, totalPages: 1 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("cell", { name: "Loja Antiga" }).waitFor();
    await page.getByRole("button", { name: "Editar" }).click();
    const dialog = page.getByRole("dialog");
    await dialog.getByText("Configuração técnica", { exact: true }).click();
    const uuid = dialog.getByRole("textbox", { name: "Identificador público (UUID)" });
    await expect(uuid).toHaveValue(registro.publicId);
    assert.equal(await uuid.evaluate((element) => element.readOnly), true);

    await dialog.getByRole("textbox", { name: "Nome da loja" }).fill("Loja Atualizada");
    await dialog.getByRole("button", { name: "Salvar alterações" }).click();
    await expect(page.getByRole("cell", { name: "Loja Atualizada" })).toBeVisible();
    await expect(page.getByRole("alert")).toContainText("Alterações salvas.");
    assert.deepEqual(chamadas, [{ method: "PUT", body: { nome: "Loja Atualizada" } }]);
});

test("confirma ativação e atualiza a situação sem recarregar a página", async (t) => {
    const page = await pageFor(t);
    let registro = loja(5, "Loja Inativa", false);
    const chamadas = [];
    await page.route("http://localhost:8080/**", async (route) => {
        const request = route.request();
        const url = new URL(request.url());
        if (url.pathname === "/lojas-virtuais/5/situacao") {
            chamadas.push({ method: request.method(), body: request.postDataJSON() });
            registro = { ...registro, ativo: true };
            return route.fulfill({ json: registro });
        }
        return route.fulfill({
            json: { items: [registro], page: 0, size: 25, totalItems: 1, totalPages: 1 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("cell", { name: "Loja Inativa" }).waitFor();
    await page.getByRole("button", { name: "Ativar ou desativar loja" }).click();
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByRole("heading", { name: "Ativar loja virtual?" })).toBeVisible();
    await dialog.getByRole("button", { name: "Ativar loja" }).click();
    await expect(page.getByRole("cell", { name: "Ativa", exact: true })).toBeVisible();
    await expect(page.getByRole("alert")).toContainText("Loja ativada.");
    assert.deepEqual(chamadas, [{ method: "PATCH", body: { ativo: true } }]);
});

test("mostra erro recuperável quando o cadastro é recusado pela API", async (t) => {
    const page = await pageFor(t);
    await page.route("http://localhost:8080/**", async (route) => {
        if (route.request().method() === "POST") {
            return route.fulfill({ status: 400, json: { detail: "Nome já utilizado." } });
        }
        return route.fulfill({
            json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("button", { name: "Adicionar loja virtual", exact: true }).first().click();
    const dialog = page.getByRole("dialog");
    await dialog.getByRole("textbox", { name: "Nome da loja" }).fill("Loja duplicada");
    await dialog.getByRole("button", { name: "Adicionar loja virtual" }).click();
    await expect(dialog.getByRole("alert").filter({ hasText: "Nome já utilizado." })).toBeVisible();
});

test("exibe carregamento enquanto a listagem aguarda a API", async (t) => {
    const page = await pageFor(t);
    let liberar;
    const espera = new Promise((resolve) => { liberar = resolve; });
    await page.route("http://localhost:8080/**", async (route) => {
        await espera;
        return route.fulfill({
            json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 },
        });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await expect(page.getByText("Carregando dados…")).toBeVisible();
    liberar();
    await expect(page.getByText("Nenhuma loja cadastrada")).toBeVisible();
});

test("mantém o conteúdo e os formulários acessíveis em viewport mobile", async (t) => {
    const page = await pageFor(t, true, { width: 390, height: 844 });
    await page.route("http://localhost:8080/**", (route) => route.fulfill({
        json: { items: [loja(6, "Loja Mobile")], page: 0, size: 25, totalItems: 1, totalPages: 1 },
    }));

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("cell", { name: "Loja Mobile" }).waitFor();
    const layout = await page.evaluate(() => ({
        viewport: window.innerWidth,
        document: document.documentElement.scrollWidth,
        main: document.querySelector("main")?.clientWidth ?? 0,
    }));
    assert.ok(layout.main > 200, `conteúdo mobile deveria manter largura útil: ${layout.main}px`);
    assert.ok(layout.document <= layout.viewport, "página não deve criar rolagem horizontal global");

    await page.getByRole("button", { name: "Editar" }).click();
    const dialog = page.getByRole("dialog");
    await expect(dialog).toBeVisible();
    assert.equal(await dialog.evaluate((element) => element.className.includes("MuiDialog-paperFullScreen")), true);
    assert.equal(await dialog.locator("input[readonly]").evaluate((element) => element.readOnly), true);
});

const avisoImagem = {
    codigo: "IMAGEM_AUSENTE", titulo: "Sem imagem", descricao: "O produto será exibido com a imagem padrão da loja.",
    orientacao: "", informativo: true, acao: "EDITAR_PRODUTO",
};

function produtoLoja(produtoId, nome, motivo = null, esgotado = false) {
    return { produtoId, nome, unidadeMedida: "UN", imagemUrl: null, publicado: false, exposicaoPermitida: false, motivo,
        pendencias: [],
        disponibilidade: { elegibilidade: { motivo, pendencias: [] }, disponibilidade: esgotado ? "SOLD_OUT" : "AVAILABLE",
            quantidadeMaxima: esgotado ? 0 : 2, estoqueBaixo: !esgotado } };
}

async function gestaoProdutos(t, { itens = [produtoLoja(10, "Produto inteiro", null, true)], viewport, interceptar, omitirUnidadeProdutoMestre = false } = {}) {
    const page = await pageFor(t, true, viewport);
    const chamadas = [];
    const porLoja = new Map();
    await page.route("http://localhost:8080/**", async route => {
        const request = route.request(), url = new URL(request.url());
        if (url.pathname === "/lojas-virtuais") return route.fulfill({ json: {
            items: [loja(1, "Loja Central"), loja(2, "Loja Praia")], page: 0, size: 25, totalItems: 2, totalPages: 1 } });
        if (url.pathname === "/lojas-virtuais/1") return route.fulfill({ json: loja(1, "Loja Central") });
        if (url.pathname === "/lojas-virtuais/2") return route.fulfill({ json: loja(2, "Loja Praia") });
        if (url.pathname === "/produtos") return route.fulfill({ json: {
            items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 } });
        if (/^\/produtos\/\d+$/.test(url.pathname)) {
            const produtoId = Number(url.pathname.split("/").at(-1));
            const produtoMestre = { id: produtoId, empresaId: 1, codigoInterno: null, codigoBarras: null,
                nome: "Produto pendente", descricao: null, unidadeMedida: "UN", precoCusto: 10, precoVenda: 0,
                estoqueAtual: 0, estoqueMinimo: 0, controlaEstoque: true, imagemPath: null, imagemUrl: null,
                ativo: true, dataCadastro: "2026-01-01T10:00:00", composto: false, categoria: null, subcategoria: null,
                marca: null, fornecedor: null, fornecedoresAdicionais: [] };
            if (omitirUnidadeProdutoMestre) delete produtoMestre.unidadeMedida;
            return route.fulfill({ json: produtoMestre });
        }
        const lojaMatch = url.pathname.match(/^\/lojas-virtuais\/(\d+)\/produtos/);
        if (!lojaMatch) return route.fulfill({ json: {} });
        const lojaId = Number(lojaMatch[1]);
        if (!porLoja.has(lojaId)) porLoja.set(lojaId, itens.map(item => ({ ...item })));
        const produtos = porLoja.get(lojaId);
        if (url.pathname.endsWith("/resumo")) return route.fulfill({ json: {
            publicados: produtos.filter(item => item.publicado).length,
            naoPublicados: produtos.filter(item => !item.publicado).length,
            comAvisosOuBloqueios: produtos.filter(item => item.motivo || item.pendencias?.length).length,
            semImagem: produtos.filter(item => !item.imagemUrl).length,
        } });
        const chamada = { method: request.method(), path: url.pathname, lojaId,
            params: Object.fromEntries(url.searchParams), body: request.method() === "PUT" ? request.postDataJSON() : null };
        chamadas.push(chamada);
        if (interceptar && await interceptar(route, chamada)) return;
        if (request.method() === "GET") {
            const busca = url.searchParams.get("busca") ?? "", pagina = Number(url.searchParams.get("page")), size = Number(url.searchParams.get("size"));
            const situacao = url.searchParams.get("situacao") ?? "TODOS";
            const filtrados = produtos.filter(item => [item.nome, item.codigoInterno ?? "", item.codigoBarras ?? ""].some(valor => valor.toLowerCase().includes(busca.toLowerCase())) &&
                (situacao === "TODOS" || situacao === "PUBLICADOS" && item.publicado || situacao === "NAO_PUBLICADOS" && !item.publicado || situacao === "SEM_IMAGEM" && !item.imagemUrl || situacao === "DISPONIVEIS" && !item.publicado && !item.motivo || situacao === "PENDENTES" && Boolean(item.motivo || item.pendencias?.length)));
            return route.fulfill({ json: { items: filtrados.slice(pagina * size, (pagina + 1) * size), page: pagina, size,
                totalItems: filtrados.length, totalPages: Math.ceil(filtrados.length / size) } });
        }
        const body = request.postDataJSON(), ids = body.produtoIds ?? [Number(url.pathname.split("/").at(-2))];
        const resultados = ids.map(id => {
            const produto = produtos.find(item => item.produtoId === id);
            const sucesso = !body.publicado || !produto.motivo, alterado = sucesso && produto.publicado !== body.publicado;
            if (sucesso) {
                produto.publicado = body.publicado; produto.publicacaoAtiva = body.publicado;
                produto.exposicaoPermitida = body.publicado && !produto.motivo;
            }
            return { produtoId: id, sucesso, publicado: produto.publicado, alterado, motivo: sucesso ? null : produto.motivo };
        });
        return route.fulfill({ json: body.produtoIds ? resultados : resultados[0] });
    });
    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("row").filter({ hasText: "Loja Central" }).getByRole("button", { name: "Gerenciar produtos" }).click();
    await expect(page.getByRole("heading", { name: "Produtos da Loja Central" })).toBeVisible();
    return { page, chamadas };
}

test("atalho do cadastro usa navegação React e mantém a sessão", async t => {
    const produto = produtoLoja(10, "Produto pendente", "PRODUTO_INATIVO");
    produto.pendencias = [
        { codigo: "PRODUTO_INATIVO", categoria: "CADASTRO", titulo: "Produto inativo", descricao: "A situação atual do cadastro está inativa.", camposResponsaveis: ["Situação: Inativo"], orientacao: "Ative o produto na edição do cadastro.", acao: "EDITAR_PRODUTO" },
        { codigo: "PRECO_INVALIDO", categoria: "COMERCIAL", titulo: "Preço de venda inválido", descricao: "A publicação exige preço de venda maior que R$ 0,00.", camposResponsaveis: ["Preço de venda: ausente ou menor/igual a R$ 0,00"], orientacao: "Informe um preço de venda maior que zero.", acao: "EDITAR_PRODUTO" },
        { codigo: "PRODUTO_COMPOSTO", categoria: "RESTRICAO", titulo: "Produto composto (Kit/Combo)", descricao: "A regra atual do ERP não permite publicar produtos compostos neste canal.", camposResponsaveis: ["Tipo do produto: composto"], orientacao: "Cadastre um produto simples para publicá-lo nesta loja.", acao: "NENHUMA" },
    ];
    const { page } = await gestaoProdutos(t, { itens: [produto] });
    let navegacoesDeDocumento = 0;
    const errosPagina = [];
    const leiturasProduto = [];
    page.on("pageerror", erro => errosPagina.push(erro.message));
    page.on("request", request => {
        if (request.isNavigationRequest()) navegacoesDeDocumento++;
        const url = new URL(request.url());
        if (url.pathname === "/produtos/10") leiturasProduto.push(request.method());
    });

    const detalhes = page.getByRole("button", { name: "Ver 3 bloqueios de Produto pendente" });
    await detalhes.focus();
    await detalhes.press("Enter");
    const popover = page.getByRole("dialog", { name: "Avisos e bloqueios" });
    await expect(popover).toContainText("Preço de venda inválido");
    await expect(popover).toContainText("Cadastre um produto simples para publicá-lo nesta loja.");
    await expect(popover.getByRole("button", { name: "Editar produto", exact: true })).toHaveCount(0);
    await page.keyboard.press("Escape");
    await expect(detalhes).toBeFocused();
    await page.getByRole("button", { name: "Editar cadastro de Produto pendente", exact: true }).click();

    await page.waitForURL(`${base}/produtos`);
    await expect(page.getByRole("main").getByRole("heading", { name: "Produtos" })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Editar produto" })).toBeVisible();
    assert.equal(navegacoesDeDocumento, 0);
    assert.ok(await page.evaluate(() => localStorage.getItem("novexa-auth")));
    assert.ok(leiturasProduto.length >= 1);
    assert.ok(leiturasProduto.every(metodo => metodo === "GET"));
    assert.deepEqual(errosPagina, []);
});

test("apresenta PRODUTO_RESTRITO em pendência estruturada e fallback sem sugerir edição cadastral", async t => {
    const estruturado = produtoLoja(20, "Restrição estruturada", "PRODUTO_RESTRITO");
    estruturado.pendencias = [{
        codigo: "PRODUTO_RESTRITO",
        categoria: "RESTRICAO",
        titulo: "Produto com restrição de exposição",
        descricao: "Este produto está sujeito a uma restrição de exposição neste canal.",
        camposResponsaveis: ["Regra de exposição: produto restrito"],
        orientacao: "A edição do cadastro não remove esta restrição. Selecione outro produto autorizado para a loja.",
        acao: "NENHUMA",
    }];
    const fallback = produtoLoja(21, "Restrição sem detalhes", "PRODUTO_RESTRITO");
    const { page } = await gestaoProdutos(t, { itens: [estruturado, fallback] });

    const popover = page.getByRole("dialog", { name: "Avisos e bloqueios" });
    await page.getByRole("button", { name: "Ver 1 bloqueio de Restrição estruturada" }).click();
    await expect(popover).toContainText("Produto com restrição de exposição");
    await expect(popover).toContainText("A edição do cadastro não remove esta restrição.");
    await mkdir("node_modules/.loja-publicacao-evidencias", { recursive: true });
    await page.screenshot({ path: "node_modules/.loja-publicacao-evidencias/depois-restrito-historico.png", fullPage: true, animations: "disabled" });
    await popover.getByRole("button", { name: "Fechar detalhes" }).click();

    await page.getByRole("button", { name: "Ver 1 bloqueio de Restrição sem detalhes" }).click();
    const listaFallback = popover;
    await expect(listaFallback).toContainText("Este produto está sujeito a uma restrição de exposição neste canal e não pode ser publicado.");
    await expect(listaFallback).toContainText("Selecione outro produto autorizado para a loja.");
    await expect(page.getByRole("button", { name: "Editar produto", exact: true })).toHaveCount(0);
});

test("explica o bloqueio por NCM e orienta conferência fiscal sem revisão ADMIN", async t => {
    const produto = produtoLoja(22, "Produto sintético restrito por NCM", "PRODUTO_RESTRITO_NCM");
    const { page } = await gestaoProdutos(t, { itens: [produto] });

    await page.getByRole("button", { name: "Ver 1 bloqueio de Produto sintético restrito por NCM" }).click();
    const detalhes = page.getByRole("dialog", { name: "Avisos e bloqueios" });
    await expect(detalhes).toContainText("Comercialização online vedada para este NCM");
    await expect(detalhes).toContainText("Confira o NCM com orientação fiscal.");
    await expect(detalhes).not.toContainText("revisão administrativa");
});

test("separa estado de publicação e disponibilidade informada pelo ERP", async t => {
    const pendente = produtoLoja(11, "Produto sem avaliação", "PRECO_INVALIDO");
    pendente.disponibilidade.disponibilidade = null;
    pendente.disponibilidade.quantidadeMaxima = undefined;
    const esgotado = produtoLoja(12, "Produto sem saldo", null, true);
    esgotado.publicado = true;
    const { page } = await gestaoProdutos(t, { itens: [pendente, esgotado] });

    const linhaPendente = page.getByRole("row").filter({ hasText: "Produto sem avaliação" });
    await expect(linhaPendente).toContainText("Não publicado");
    await expect(linhaPendente).toContainText("Não avaliada");
    const linhaEsgotada = page.getByRole("row").filter({ hasText: "Produto sem saldo" });
    await expect(linhaEsgotada).toContainText("Publicado");
    await expect(linhaEsgotada).toContainText("Sem saldo disponível");
});

test("cadastro de produtos abre por acesso direto e atualização com autenticação", async t => {
    const page = await pageFor(t);
    await page.route("http://localhost:8080/**", route => route.fulfill({
        status: 503, json: { message: "API sintética indisponível" },
    }));

    for (let tentativa = 0; tentativa < 2; tentativa++) {
        await page.goto(`${base}/produtos`);
        await expect(page.getByRole("main").getByRole("heading", { name: "Produtos" })).toBeVisible();
        assert.equal(new URL(page.url()).pathname, "/produtos");
        assert.ok(await page.evaluate(() => localStorage.getItem("novexa-auth")));
        if (tentativa === 0) await page.reload();
    }
});

test("publicação: operações individuais usam a loja selecionada e permitem produto esgotado", async t => {
    const item = { ...produtoLoja(10, "Produto inteiro", null, true), categoriaId: 4, categoriaNome: "Bebidas" };
    const { page, chamadas } = await gestaoProdutos(t, { itens: [item] });
    await expect(page.getByRole("cell", { name: "Bebidas", exact: true })).toBeVisible();
    await page.getByRole("button", { name: "Publicar Produto inteiro", exact: true }).click();
    await expect(page.getByRole("button", { name: "Despublicar Produto inteiro", exact: true })).toBeEnabled();
    await expect(page.getByRole("button", { name: "Publicados 1", exact: true })).toBeVisible();
    assert.deepEqual(chamadas.find(item => item.method === "PUT"), {
        method: "PUT", path: "/lojas-virtuais/1/produtos/10/publicacao", lojaId: 1, params: {}, body: { publicado: true } });
    await page.getByRole("button", { name: "Despublicar Produto inteiro", exact: true }).click();
    await expect(page.getByRole("button", { name: "Publicar Produto inteiro", exact: true })).toBeEnabled();
    await expect(page.getByRole("button", { name: "Publicados 0", exact: true })).toBeVisible();
    await page.getByRole("button", { name: "Voltar às lojas" }).click();
    await page.getByRole("row").filter({ hasText: "Loja Praia" }).getByRole("button", { name: "Gerenciar produtos" }).click();
    await expect(page.getByRole("heading", { name: "Produtos da Loja Praia" })).toBeVisible();
    await expect(page.getByRole("button", { name: "Publicar Produto inteiro", exact: true })).toBeEnabled();
    assert.equal(chamadas.at(-1).lojaId, 2);
});

test("publicação com avisos informativos é direta, sem confirmação adicional", async t => {
    const pendencias = [
        avisoImagem,
    ];
    const item = { ...produtoLoja(10, "Produto com avisos"), pendencias };
    const { page, chamadas } = await gestaoProdutos(t, { itens: [item] });

    const publicar = page.getByRole("button", { name: "Publicar Produto com avisos", exact: true });
    await expect(publicar).toBeVisible();
    await mkdir("node_modules/.loja-publicacao-evidencias", { recursive: true });
    await page.screenshot({ path: "node_modules/.loja-publicacao-evidencias/antes-publicacao-direta.png", fullPage: true, animations: "disabled" });
    await publicar.click();
    await expect(page.getByRole("button", { name: "Despublicar Produto com avisos", exact: true })).toBeEnabled();
    await expect(page.getByRole("button", { name: "Publicados 1", exact: true })).toBeVisible();
    assert.deepEqual(chamadas.find(item => item.method === "PUT").body, { publicado: true });
    await expect(page.getByRole("dialog")).toHaveCount(0);
    await page.screenshot({ path: "node_modules/.loja-publicacao-evidencias/depois-publicacao-direta.png", fullPage: true, animations: "disabled" });
});

test("edição de cadastro abre o produto solicitado e o cancelamento retorna à gestão da loja", async t => {
    const item = produtoLoja(10, "Produto para editar");
    const page = await pageFor(t);
    const errosPagina = [];
    page.on("pageerror", erro => errosPagina.push(erro.message));
    const pedidos = [];
    await page.route("http://localhost:8080/**", async route => {
        const request = route.request(), url = new URL(request.url());
        pedidos.push({ method: request.method(), path: url.pathname });
        if (url.pathname === "/lojas-virtuais") return route.fulfill({ json: {
            items: [loja(1, "Loja Central")], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        if (url.pathname === "/lojas-virtuais/1") return route.fulfill({ json: loja(1, "Loja Central") });
        if (url.pathname === "/lojas-virtuais/1/produtos/resumo") return route.fulfill({ json: {
            publicados: 0, naoPublicados: 1, comAvisosOuBloqueios: 1, semImagem: 1 } });
        if (url.pathname === "/lojas-virtuais/1/produtos") return route.fulfill({ json: {
            items: [item], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        if (url.pathname === "/produtos/10") return route.fulfill({ status: 503, json: { message: "Falha sintética ao consultar cadastro." } });
        if (url.pathname === "/produtos") return route.fulfill({ json: {
            items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 } });
        return route.fulfill({ json: {} });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("row").filter({ hasText: "Loja Central" }).getByRole("button", { name: "Gerenciar produtos" }).click();
    await page.getByRole("button", { name: "Editar cadastro de Produto para editar" }).click();
    await expect(page).toHaveURL(/\/produtos$/);
    await expect(page.getByRole("dialog").getByRole("alert").filter({ hasText: "Falha sintética ao consultar cadastro." }).first()).toBeVisible();
    await expect(page.getByRole("dialog").getByRole("heading", { name: "Editar produto" })).toBeVisible();
    assert.deepEqual(errosPagina, [], "um cadastro parcialmente carregado não deve derrubar o formulário");
    assert.ok(pedidos.some(pedido => pedido.method === "GET" && pedido.path === "/produtos/10"));
    await page.getByRole("dialog").getByRole("button", { name: "Cancelar" }).click();
    await expect(page.getByRole("heading", { name: "Produtos da Loja Central" })).toBeVisible();
});

test("edição contextual mantém unidade padrão quando o cadastro retornado é parcial", async t => {
    const { page } = await gestaoProdutos(t, { omitirUnidadeProdutoMestre: true });
    await page.getByRole("button", { name: "Editar cadastro de Produto inteiro" }).click();

    const dialog = page.getByRole("dialog");
    await expect(dialog.getByRole("heading", { name: "Editar produto" })).toBeVisible();
    await dialog.getByRole("tab", { name: "Preços e estoque" }).click();
    await expect(dialog.getByRole("textbox", { name: "Unidade de medida" })).toHaveValue("UN");
});

test("preserva busca, filtro, página e foco ao voltar da edição contextual", async t => {
    const itens = Array.from({ length: 30 }, (_, indice) => produtoLoja(indice + 1, `Produto ${String(indice + 1).padStart(2, "0")}`));
    const { page } = await gestaoProdutos(t, { itens });

    const busca = page.getByRole("textbox", { name: "Pesquisar produtos" });
    await busca.fill("Produto");
    await expect(page.getByText("1–25 de 30")).toBeVisible();
    const publicaveis = page.getByRole("button", { name: "Publicáveis" });
    await publicaveis.click();
    await expect(publicaveis).toHaveAttribute("aria-pressed", "true");
    await page.getByRole("button", { name: "Próxima página" }).click();
    await expect(page.getByText("26–30 de 30")).toBeVisible();

    const linha = page.getByRole("row").filter({ hasText: "Produto 29" });
    await linha.getByRole("button", { name: "Editar cadastro de Produto 29" }).click();
    await expect(page.getByRole("dialog").getByRole("heading", { name: "Editar produto" })).toBeVisible();
    await page.getByRole("dialog").getByRole("button", { name: "Cancelar" }).click();

    await expect(page.getByRole("heading", { name: "Produtos da Loja Central" })).toBeVisible();
    await expect(page.getByRole("textbox", { name: "Pesquisar produtos" })).toHaveValue("Produto");
    await expect(page.getByRole("button", { name: "Publicáveis" })).toHaveAttribute("aria-pressed", "true");
    await expect(page.getByText("26–30 de 30")).toBeVisible();
    await expect(page.getByRole("row").filter({ hasText: "Produto 29" }).getByRole("button", { name: "Editar cadastro de Produto 29" })).toBeFocused();
});

test("editar cadastro e salvar retorna à loja com os avisos atualizados", async t => {
    let precoInvalido = true;
    const item = { ...produtoLoja(10, "Produto para editar", "PRECO_INVALIDO"), imagemUrl: "https://example.test/produto.webp",
        pendencias: [{ codigo: "PRECO_INVALIDO", titulo: "Preço de venda inválido", descricao: "A publicação exige preço positivo.",
            orientacao: "Informe um preço de venda maior que zero.", informativo: false, acao: "EDITAR_PRODUTO" }] };
    const cadastro = { id: 10, empresaId: 1, nome: item.nome, codigoInterno: "10", codigoBarras: null,
        descricao: "", unidadeMedida: "UN", precoCusto: 3, precoVenda: 0, estoqueAtual: 1,
        estoqueMinimo: 0, controlaEstoque: true, ativo: true, composto: false, imagemUrl: item.imagemUrl,
        imagemPath: "empresas/1/produtos/10/sintetico.webp", fornecedoresAdicionais: [] };
    const page = await pageFor(t);
    const chamadas = [];
    await page.route("http://localhost:8080/**", async route => {
        const request = route.request(), url = new URL(request.url());
        chamadas.push({ method: request.method(), path: url.pathname });
        if (url.pathname === "/lojas-virtuais") return route.fulfill({ json: {
            items: [loja(1, "Loja Central")], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        if (url.pathname === "/lojas-virtuais/1") return route.fulfill({ json: loja(1, "Loja Central") });
        if (url.pathname === "/lojas-virtuais/1/produtos/resumo") return route.fulfill({ json: {
            publicados: 0, naoPublicados: 1, comAvisosOuBloqueios: precoInvalido ? 1 : 0, semImagem: 0 } });
        if (url.pathname === "/lojas-virtuais/1/produtos") return route.fulfill({ json: {
            items: [precoInvalido ? item : { ...item, motivo: null, pendencias: [], disponibilidade: { ...item.disponibilidade, elegibilidade: { motivo: null } } }], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        if (url.pathname === "/produtos/10" && request.method() === "GET") return route.fulfill({ json: cadastro });
        if (url.pathname === "/produtos/10" && request.method() === "PUT") {
            Object.assign(cadastro, request.postDataJSON());
            precoInvalido = cadastro.precoVenda <= 0;
            return route.fulfill({ json: cadastro });
        }
        if (url.pathname === "/produtos" && request.method() === "GET") return route.fulfill({ json: {
            items: [cadastro], page: 0, size: 25, totalItems: 1, totalPages: 1 } });
        if (url.pathname === "/produtos/composicao/capacidade") return route.fulfill({ json: { habilitado: true } });
        return route.fulfill({ json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 } });
    });

    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("row").filter({ hasText: "Loja Central" }).getByRole("button", { name: "Gerenciar produtos" }).click();
    await page.getByRole("button", { name: "Editar cadastro" }).click();
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByRole("heading", { name: "Editar produto" })).toBeVisible();
    await dialog.getByRole("tab", { name: "Preços e estoque" }).click();
    await dialog.getByLabel("Preço de venda").fill("1200");
    await dialog.getByRole("button", { name: "Salvar alterações" }).click();
    await expect(page.getByRole("heading", { name: "Produtos da Loja Central" })).toBeVisible();
    await expect(page.getByText("Descrição não informada", { exact: true })).toHaveCount(0);
    await expect(page.getByRole("button", { name: "Avisos e bloqueios 0", exact: true })).toBeVisible();
    assert.ok(chamadas.some(item => item.method === "PUT" && item.path === "/produtos/10"));
    assert.ok(chamadas.filter(item => item.method === "GET" && item.path === "/lojas-virtuais/1/produtos").length >= 2);
});

test("publica produto automatico com a acao normal sem etapa de classificacao", async t => {
    const item = produtoLoja(17, "Produto automático");
    item.disponibilidade.elegibilidade = { motivo: null, elegibilidadeOnline: "APPROVED",
        motivoElegibilidade: "SEM_RESTRICAO_ESPECIFICA", pendencias: [] };
    const { page, chamadas } = await gestaoProdutos(t, { itens: [item] });

    await expect(page.getByRole("button", { name: "Publicar Produto automático", exact: true })).toBeEnabled();
    await expect(page.getByRole("button", { name: /Confirmar elegibilidade online/ })).toHaveCount(0);
    await page.getByRole("button", { name: "Publicar Produto automático", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "1 publicado; 0 rejeitados." })).toBeVisible();
    assert.equal(chamadas.filter(item => item.method === "POST").length, 0);
    assert.ok(chamadas.some(item => item.method === "PUT" && item.body?.publicado === true));
});

test("publicacao independe da antiga classificacao e preserva bloqueios comerciais", async t => {
    const itens = [produtoLoja(1, "Permitido"), produtoLoja(2, "Kit", "PRODUTO_COMPOSTO"),
        { ...produtoLoja(3, "Por peso"), unidadeMedida: "KG" }, { ...produtoLoja(4, "Unidade legada"), unidadeMedida: "CX-LEGACY" },
        produtoLoja(5, "Inativo", "PRODUTO_INATIVO"), produtoLoja(6, "Sem preco", "PRECO_INVALIDO")];
    itens[0].pendencias = [avisoImagem];
    const { page, chamadas } = await gestaoProdutos(t, { itens });
    await page.getByRole("checkbox").first().check();
    await page.getByRole("button", { name: "Publicar selecionados", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "3 publicados; 3 rejeitados." })).toBeVisible();
    const resultado = page.locator("ul[aria-label]").filter({ hasText: "Kits e produtos compostos" });
    for (const texto of ["Kits e produtos compostos", "Produto inativo", "Pre\u00e7o inv\u00e1lido"]) {
        await expect(resultado).toContainText(texto);
    }
    await expect(page.getByRole("checkbox", { name: "Selecionar Permitido", exact: true })).not.toBeChecked();
    await expect(page.getByRole("checkbox", { name: "Selecionar Por peso", exact: true })).not.toBeChecked();
    await expect(page.getByRole("checkbox", { name: "Selecionar Unidade legada", exact: true })).not.toBeChecked();
    await expect(page.getByRole("checkbox", { name: "Selecionar Kit", exact: true })).toBeChecked();
    assert.deepEqual(chamadas.find(item => item.method === "PUT").body, { produtoIds: [1, 2, 3, 4, 5, 6], publicado: true });
    await mkdir("node_modules/.loja-publicacao-evidencias", { recursive: true });
    await expect(page.getByRole("button", { name: "Publicar selecionados", exact: true })).toBeEnabled();
    await page.screenshot({ path: "node_modules/.loja-publicacao-evidencias/desktop.png", fullPage: true, animations: "disabled" });
    await page.getByRole("button", { name: "Limpar seleção", exact: true }).click();
    await page.getByRole("checkbox", { name: "Selecionar Permitido", exact: true }).check();
    await page.getByRole("button", { name: "Despublicar selecionados", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "1 despublicado; 0 rejeitados." })).toBeVisible();
    await expect(page.getByRole("region", { name: "Ações dos produtos selecionados" })).toHaveCount(0);
});

test("publicação: pesquisa, paginação e contexto são preservados após operação; seleção é por página", async t => {
    const itens = Array.from({ length: 52 }, (_, i) => produtoLoja(i + 1, `Produto ${String(i + 1).padStart(2, "0")}`));
    const { page, chamadas } = await gestaoProdutos(t, { itens });
    await page.getByRole("checkbox", { name: "Selecionar Produto 01", exact: true }).check();
    await page.getByRole("textbox", { name: "Pesquisar produtos" }).fill("Produto");
    await expect(page.getByRole("region", { name: "Ações dos produtos selecionados" })).toHaveCount(0);
    await expect.poll(() => chamadas.at(-1)?.params.busca).toBe("Produto");
    await expect(page.getByRole("button", { name: "Publicar Produto 01", exact: true })).toBeEnabled();
    await page.getByRole("button", { name: "Próxima página" }).click();
    await page.getByRole("button", { name: "Publicar Produto 26", exact: true }).click();
    await expect(page.getByRole("button", { name: "Despublicar Produto 26", exact: true })).toBeEnabled();
    assert.equal(chamadas.at(-1).params.page, "1"); assert.equal(chamadas.at(-1).params.busca, "Produto");
    assert.equal(chamadas.at(-1).params.size, "25");
    await expect(page.getByRole("textbox", { name: "Pesquisar produtos" })).toHaveValue("Produto");
    await page.getByRole("checkbox", { name: "Selecionar Produto 26", exact: true }).check();
    await page.getByRole("button", { name: "Próxima página" }).click();
    await expect(page.getByRole("button", { name: "Publicar Produto 51", exact: true })).toBeVisible();
    await expect(page.getByRole("region", { name: "Ações dos produtos selecionados" })).toHaveCount(0);
    await page.getByRole("checkbox", { name: "Selecionar Produto 51", exact: true }).check();
    await page.getByRole("button", { name: "Publicáveis", exact: true }).click();
    await expect.poll(() => chamadas.at(-1)?.params.situacao).toBe("DISPONIVEIS");
    assert.equal(chamadas.at(-1).params.page, "0");
    assert.equal(chamadas.at(-1).params.busca, "Produto");
    await expect(page.getByRole("button", { name: "Publicáveis", exact: true })).toHaveAttribute("aria-pressed", "true");
    await expect(page.getByRole("region", { name: "Ações dos produtos selecionados" })).toHaveCount(0);
    await page.getByRole("button", { name: "Voltar às lojas" }).click();
    await expect(page.getByRole("cell", { name: "Loja Central" })).toBeVisible();
});

test("publicação: falhas de consulta e lote são recuperáveis e preservam a seleção", async t => {
    let falharConsulta = true, falharOperacao = true;
    const { page } = await gestaoProdutos(t, { interceptar: async (route, chamada) => {
        if (chamada.method === "GET" && falharConsulta) {
            falharConsulta = false; await route.fulfill({ status: 503, json: "Não foi possível consultar os produtos." }); return true;
        }
        if (chamada.method === "PUT" && falharOperacao) {
            await route.fulfill({ status: 503, json: "Publicação temporariamente indisponível." }); return true;
        }
        return false;
    } });
    await page.getByRole("button", { name: "Tentar novamente" }).click();
    await page.getByRole("checkbox", { name: "Selecionar Produto inteiro", exact: true }).check();
    await page.getByRole("button", { name: "Publicar selecionados", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "Publicação temporariamente indisponível." })).toBeVisible();
    await expect(page.getByRole("checkbox", { name: "Selecionar Produto inteiro", exact: true })).toBeChecked();
    await expect(page.getByRole("list", { name: "Resultado das publicações" })).toHaveCount(0);
    falharOperacao = false;
    await page.getByRole("button", { name: "Publicar selecionados", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "1 publicado; 0 rejeitados." })).toBeVisible();
});

test("publicação: requisição em andamento impede envio duplicado e troca da loja", async t => {
    let liberar;
    const espera = new Promise(resolve => { liberar = resolve; }); t.after(() => liberar());
    const { page, chamadas } = await gestaoProdutos(t, { interceptar: async (_route, chamada) => {
        if (chamada.method === "PUT") await espera;
        return false;
    } });
    const botao = page.getByRole("button", { name: "Publicar Produto inteiro", exact: true });
    await expect(botao).toBeEnabled();
    await botao.evaluate(elemento => { elemento.click(); elemento.click(); });
    await expect(page.getByRole("status")).toContainText("Atualizando publicações…");
    await expect(page.getByRole("button", { name: "Voltar às lojas" })).toBeDisabled();
    assert.equal(chamadas.filter(item => item.method === "PUT").length, 1);
    liberar();
    await expect(page.getByRole("button", { name: "Despublicar Produto inteiro", exact: true })).toBeEnabled();
});

test("publicação: sucesso seguido de falha na atualização preserva resultado e permite recuperar somente a leitura", async t => {
    let escrita = false, falharConsulta = true;
    const { page, chamadas } = await gestaoProdutos(t, { interceptar: async (route, chamada) => {
        if (chamada.method === "PUT") escrita = true;
        if (chamada.method === "GET" && escrita && falharConsulta) {
            await route.fulfill({ status: 503, json: { message: "Consulta indisponível." } });
            return true;
        }
        return false;
    } });
    await page.getByRole("button", { name: "Publicar Produto inteiro", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "1 publicado; 0 rejeitados." })).toBeVisible();
    await expect(page.getByText(/O resultado da operação está acima/)).toBeVisible();
    falharConsulta = false;
    await page.getByRole("button", { name: "Tentar novamente" }).click();
    await expect(page.getByRole("button", { name: "Despublicar Produto inteiro", exact: true })).toBeEnabled();
    assert.equal(chamadas.filter(item => item.method === "PUT").length, 1);
});

test("loja: cadastro pendente impede envio repetido e falha permite nova tentativa explícita", async t => {
    const page = await pageFor(t);
    let liberar, envios = 0;
    const espera = new Promise(resolve => { liberar = resolve; });
    t.after(() => liberar());
    await page.route("http://localhost:8080/**", async route => {
        if (route.request().method() === "POST") {
            envios++;
            if (envios === 1) {
                await espera;
                return route.fulfill({ status: 503, json: { message: "Serviço indisponível." } });
            }
            return route.fulfill({ status: 201, json: loja(3, "Loja Norte") });
        }
        return route.fulfill({ json: { items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 } });
    });
    await page.goto(`${base}/minha-loja-virtual`);
    await page.getByRole("button", { name: "Adicionar loja virtual", exact: true }).first().click();
    const dialog = page.getByRole("dialog");
    await dialog.getByRole("textbox", { name: "Nome da loja" }).fill("Loja Norte");
    await dialog.getByRole("button", { name: "Adicionar loja virtual" }).evaluate(el => { el.click(); el.click(); });
    await expect(dialog.getByRole("status")).toHaveText("Salvando loja…");
    await expect(dialog.getByRole("button", { name: "Cancelar" })).toBeDisabled();
    assert.equal(envios, 1);
    liberar();
    await expect(dialog.getByRole("alert").filter({ hasText: "Serviço indisponível." })).toBeVisible();
    await expect(dialog.getByRole("textbox", { name: "Nome da loja" })).toHaveValue("Loja Norte");
    await dialog.getByRole("button", { name: "Adicionar loja virtual" }).click();
    await expect(page.getByRole("alert").filter({ hasText: "Loja cadastrada." })).toBeVisible();
    assert.equal(envios, 2);
});

test("publicação: mobile permite seleção por teclado e não causa rolagem horizontal global", async t => {
    const nome = "Produto com nome bastante longo para conferir a quebra de linhas na gestão da loja";
    const { page } = await gestaoProdutos(t, { viewport: { width: 390, height: 844 }, itens: [produtoLoja(10, nome)] });
    const checkbox = page.getByRole("checkbox", { name: `Selecionar ${nome}`, exact: true });
    await checkbox.focus(); await checkbox.press("Space");
    await page.getByRole("button", { name: "Publicar selecionados", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "1 publicado; 0 rejeitados." })).toBeVisible();
    await expect(page.getByRole("button", { name: `Despublicar ${nome}`, exact: true })).toBeEnabled();
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth));
    await mkdir("node_modules/.loja-publicacao-evidencias", { recursive: true });
    await page.screenshot({ path: "node_modules/.loja-publicacao-evidencias/mobile.png", fullPage: true, animations: "disabled" });
});

test("redesign: capturas desktop e mobile com categoria e estados reais do contrato simulado", async t => {
    const itens = [
        { ...produtoLoja(10, "Água Mineral 500ml"), codigoInterno: "AGUA-500", precoVenda: 3, categoriaNome: "Bebidas", publicado: true },
        { ...produtoLoja(11, "Suco de Laranja 1L", null, true), unidadeMedida: "L", codigoInterno: "SUCO-1L", precoVenda: 12.9, categoriaNome: "Bebidas" },
        { ...produtoLoja(12, "Produto a classificar"), unidadeMedida: "CX-LEGACY", codigoInterno: "PROD-12", precoVenda: 9.5 },
    ];
    const { page } = await gestaoProdutos(t, { itens, viewport: { width: 1672, height: 941 } });
    const pasta = resolve(process.env.NOVEXA_LOJA_VIRTUAL_SCREENSHOTS ?? "../docs/audits/assets/loja-virtual-redesign");
    await mkdir(pasta, { recursive: true });
    await expect(page.getByRole("cell", { name: "Bebidas", exact: true }).first()).toBeVisible();
    for (const [tamanho, viewport] of [["desktop", { width: 1672, height: 941 }], ["mobile", { width: 390, height: 844 }]]) {
        await page.setViewportSize(viewport);
        await expect(page.getByRole("heading", { name: "Produtos da Loja Central" })).toBeVisible();
        await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(viewport.width);
        await page.screenshot({ path: resolve(pasta, `produtos-${tamanho}.png`), fullPage: true, animations: "disabled" });
    }
    await page.getByRole("button", { name: "Voltar às lojas" }).click();
    for (const [tamanho, viewport] of [["desktop", { width: 1672, height: 941 }], ["mobile", { width: 390, height: 844 }]]) {
        await page.setViewportSize(viewport);
        await expect(page.getByRole("main").getByRole("heading", { name: "Minha Loja Virtual" })).toBeVisible();
        await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(viewport.width);
        await page.screenshot({ path: resolve(pasta, `lojas-${tamanho}.png`), fullPage: true, animations: "disabled" });
    }
});

test("cards filtram o catálogo completo, preservam a busca e abrem os avisos sem expandir a linha", async t => {
    const imagem = "data:image/gif;base64,R0lGODlhAQABAAAAACw=";
    const itens = [
        { ...produtoLoja(1, "Água mineral"), publicado: true, imagemUrl: imagem },
        { ...produtoLoja(2, "Água com gás"), publicado: true, pendencias: [avisoImagem] },
        { ...produtoLoja(3, "Suco de laranja"), pendencias: [avisoImagem], codigoInterno: "SUCO-01" },
        { ...produtoLoja(4, "Kit de bebidas", "PRODUTO_COMPOSTO"), pendencias: [{
            codigo: "PRODUTO_COMPOSTO", titulo: "Produto composto", descricao: "O kit não pode ser publicado neste canal.",
            orientacao: "Selecione um produto simples.", informativo: false,
        }, avisoImagem] },
        ...Array.from({ length: 24 }, (_, i) => ({
            ...produtoLoja(i + 5, `Produto ${i + 5}`), imagemUrl: imagem,
        })),
    ];
    const { page, chamadas } = await gestaoProdutos(t, { itens, viewport: { width: 1366, height: 768 } });
    const pasta = process.env.NOVEXA_HOTFIX_SCREENSHOTS;
    if (pasta) await mkdir(pasta, { recursive: true });
    async function capturar(nome) {
        if (pasta) await page.screenshot({ path: resolve(pasta, `${nome}.png`), animations: "disabled" });
    }
    await expect(page.getByRole("button", { name: "Publicados 2", exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Não publicados 26", exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Avisos e bloqueios 3", exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Sem imagem 3", exact: true })).toBeVisible();
    await expect(page.getByLabel("Situação da publicação")).toHaveCount(0);
    await capturar("geral-1366-claro");

    const proxima = page.getByRole("button", { name: /next page|próxima página/i });
    await proxima.click();
    await expect.poll(() => chamadas.at(-1).params.page).toBe("1");

    for (const [rotulo, situacao, total, nome] of [
        ["Publicados 2", "PUBLICADOS", 2, "publicados"],
        ["Não publicados 26", "NAO_PUBLICADOS", 26, "nao-publicados"],
        ["Avisos e bloqueios 3", "PENDENTES", 3, "avisos"],
        ["Sem imagem 3", "SEM_IMAGEM", 3, "sem-imagem"],
    ]) {
        const card = page.getByRole("button", { name: rotulo, exact: true });
        const resposta = page.waitForResponse(response => new URL(response.url()).searchParams.get("situacao") === situacao);
        await card.click();
        assert.equal((await (await resposta).json()).totalItems, total);
        await expect(card).toHaveAttribute("aria-pressed", "true");
        await expect.poll(() => chamadas.at(-1).params.page).toBe("0");
        await expect(page.getByRole("row")).toHaveCount(Math.min(25, total) + 1);
        await capturar(nome);
        if (situacao === "NAO_PUBLICADOS") await expect(page.getByText("Kit de bebidas", { exact: true })).toBeVisible();
    }

    const linha = page.locator("tr").filter({ hasText: "Água com gás" });
    const altura = (await linha.boundingBox()).height;
    const detalhes = linha.getByRole("button", { name: "Ver 1 aviso de Água com gás", exact: true });
    await detalhes.click();
    const popover = page.getByRole("dialog", { name: "Avisos e bloqueios" });
    await expect(popover).toContainText(avisoImagem.descricao);
    assert.equal((await linha.boundingBox()).height, altura);
    assert.ok(await popover.evaluate(el => el.scrollWidth <= el.clientWidth));
    await capturar("detalhe-aviso");
    await page.keyboard.press("Escape");

    const busca = page.getByRole("textbox", { name: "Pesquisar produtos" });
    await busca.fill("SUCO-01");
    await expect(page.getByRole("row")).toHaveCount(2);
    await expect(page.getByText("Suco de laranja", { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: "Sem imagem 3", exact: true })).toHaveAttribute("aria-pressed", "true");
    await capturar("pesquisa-com-filtro");
    await page.getByRole("button", { name: "Publicáveis", exact: true }).click();
    await expect.poll(() => chamadas.at(-1).params.situacao).toBe("DISPONIVEIS");
    await expect(busca).toHaveValue("SUCO-01");

    const semImagem = page.getByRole("button", { name: "Sem imagem 3", exact: true });
    await semImagem.focus();
    await semImagem.press("Space");
    await expect(semImagem).toHaveAttribute("aria-pressed", "true");
    await expect(page.getByRole("button", { name: "Publicáveis", exact: true })).toHaveAttribute("aria-pressed", "false");
    await semImagem.press("Space");
    const todos = page.getByRole("button", { name: "Todos", exact: true });
    await expect(todos).toHaveAttribute("aria-pressed", "true");
    await page.getByRole("button", { name: "Publicáveis", exact: true }).click();
    await todos.click();
    await expect(busca).toHaveValue("SUCO-01");

    await busca.fill("");
    await expect(page.getByRole("row")).toHaveCount(26);
    await page.setViewportSize({ width: 1920, height: 1080 });
    await page.emulateMedia({ colorScheme: "dark" });
    await capturar("geral-1920-escuro");
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(page.getByRole("row")).toHaveCount(0);
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
    await capturar("geral-mobile-escuro");
    const detalhesMobile = page.getByRole("button", { name: "Ver 1 aviso de Água com gás", exact: true });
    await detalhesMobile.click();
    await expect(popover).toBeVisible();
    assert.ok(await popover.evaluate(el => el.scrollWidth <= el.clientWidth));
    await capturar("detalhe-mobile-escuro");
    await page.keyboard.press("Escape");
    await page.emulateMedia({ colorScheme: "light" });
    await capturar("geral-mobile-claro");
});
