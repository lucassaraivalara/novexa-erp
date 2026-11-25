import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { createServer } from "vite";
import { chromium } from "@playwright/test";

let server, browser, url;
const cors = { "access-control-allow-origin": "*", "access-control-allow-headers": "*", "access-control-allow-methods": "GET,POST,OPTIONS" };
const devolucao = { id: 12, vendaId: 77, dataHora: "2026-11-09T15:30:00", operador: "Gerente Loja",
    motivo: "Embalagem violada", valorReembolso: 5.25, valorAbatimento: 0, valorRestauracao: 0,
    valorCredito: 0, componentes: [], sessaoCaixaId: 6, movimentacaoCaixaId: 88,
    comprovanteNaoFiscal: true, itens: [{ itemVendaId: 901, nomeProduto: "Café moído", quantidade: 0.5,
        condicao: "AVARIADO", valorElegivel: 5.25, movimentacaoEstoqueId: null }] };
const elegibilidade = { vendaId: 77, elegivel: true, bloqueios: [], situacaoDevolucao: "NENHUMA",
    valorDividaPendente: 0, valorCreditoConsumido: 0, clienteId: null, itens: [{ itemVendaId: 901,
    produto: "Café moído", quantidadeOriginal: 1, quantidadeDevolvida: 0.25, quantidadeRestante: 0.75,
    valorElegivelOriginal: 10, valorDevolvido: 2.5, valorRestante: 7.5 }] };
const fixture = `
import React from 'react';
import { createRoot } from 'react-dom/client';
import { CssBaseline, ThemeProvider } from '@mui/material';
import { BrowserRouter } from 'react-router-dom';
import Devolucoes from '/src/pages/Vendas/Devolucoes.tsx';
import theme from '/src/theme/theme.ts';
createRoot(document.getElementById('root')).render(React.createElement(ThemeProvider, { theme },
 React.createElement(CssBaseline), React.createElement(BrowserRouter, null, React.createElement(Devolucoes))));
`;

before(async () => {
    server = await createServer({ cacheDir: "node_modules/.vite-devolucoes-tests",
        server: { host: "127.0.0.1", port: 0, hmr: false },
        plugins: [{ name: "devolucoes-fixture",
            resolveId(id) { if (id === "/devolucoes-fixture.js") return "\0devolucoes-fixture.js"; },
            load(id) { if (id === "\0devolucoes-fixture.js") return fixture; },
            configureServer(vite) { vite.middlewares.use("/__devolucoes", async (_req, res) => {
                res.setHeader("Content-Type", "text/html");
                res.end(await vite.transformIndexHtml("/__devolucoes", '<div id="root"></div><script type="module" src="/devolucoes-fixture.js"></script>'));
            }); },
        }],
    });
    await server.listen();
    url = `http://127.0.0.1:${server.httpServer.address().port}/__devolucoes`;
    browser = await chromium.launch({ headless: true });
});
after(async () => { await browser?.close(); await server?.close(); });

async function abrir(t, options = {}) {
    const page = await browser.newPage({ viewport: options.viewport ?? { width: 1440, height: 900 } });
    t.after(() => page.close());
    const state = { requests: [], posts: [], erroBloqueio: options.erroBloqueio ?? false,
        falharPostUmaVez: options.falharPostUmaVez ?? false, erroPostStatus: options.erroPostStatus ?? 0 };
    const perfil = options.perfil ?? "ADMIN";
    await page.addInitScript(perfil => localStorage.setItem("novexa-auth", JSON.stringify({ token: "local-fixture", id: 55, perfil, empresa: { id: 1 } })), perfil);
    await page.route("http://localhost:8080/**", async route => {
        const request = route.request(), parsed = new URL(request.url());
        if (request.method() === "OPTIONS") return route.fulfill({ status: 204, headers: cors });
        state.requests.push({ method: request.method(), path: parsed.pathname, params: Object.fromEntries(parsed.searchParams) });
        if (parsed.pathname === "/financeiro/caixas/sessoes/abertas" && request.method() === "GET")
            return route.fulfill({ status: 200, headers: cors, contentType: "application/json", body: JSON.stringify([
                { sessaoId: 15, caixaId: 4, descricaoCaixa: "Caixa principal", saldoInicial: 100,
                    dataHoraAbertura: "2026-11-10T08:00:00", operadorAbertura: { id: 55, nome: "Gerente Loja" } },
                { sessaoId: 16, caixaId: 5, descricaoCaixa: "Caixa de outro operador", saldoInicial: 100,
                    dataHoraAbertura: "2026-11-10T08:00:00", operadorAbertura: { id: 99, nome: "Operador" } },
            ]) });
        if (parsed.pathname === "/devolucoes" && request.method() === "GET") {
            if (state.erroBloqueio) return route.fulfill({ status: 423, headers: cors, contentType: "text/plain", body: "Devoluções aguardam liberação comercial." });
            return route.fulfill({ status: 200, headers: cors, contentType: "application/json", body: JSON.stringify({
                items: [{ id: 12, vendaId: 77, dataHora: devolucao.dataHora, operador: devolucao.operador,
                    motivo: devolucao.motivo, valorReembolso: devolucao.valorReembolso }],
                page: Number(parsed.searchParams.get("page") ?? 0), size: Number(parsed.searchParams.get("size") ?? 25), totalItems: 31, totalPages: 2,
            }) });
        }
        if (parsed.pathname === "/devolucoes/12" && request.method() === "GET")
            return route.fulfill({ status: 200, headers: cors, contentType: "application/json", body: JSON.stringify(devolucao) });
        if (parsed.pathname === "/devolucoes/vendas/77/elegibilidade" && request.method() === "GET") {
            if (state.erroBloqueio) return route.fulfill({ status: 423, headers: cors, contentType: "text/plain", body: "Validação fiscal e autorização são necessárias." });
            return route.fulfill({ status: 200, headers: cors, contentType: "application/json", body: JSON.stringify(elegibilidade) });
        }
        if (parsed.pathname === "/devolucoes" && request.method() === "POST") {
            state.posts.push({ body: request.postDataJSON(), headers: request.headers() });
            if (state.erroPostStatus) return route.fulfill({ status: state.erroPostStatus, headers: cors,
                contentType: "text/plain", body: "Conflito: saldo de caixa insuficiente." });
            if (state.falharPostUmaVez) {
                state.falharPostUmaVez = false;
                return route.abort("failed");
            }
            return route.fulfill({ status: 201, headers: cors, contentType: "application/json", body: JSON.stringify(devolucao) });
        }
        throw new Error(`HTTP inesperado: ${request.method()} ${parsed.pathname}`);
    });
    await page.goto(url);
    await page.getByRole("heading", { name: "Devoluções", exact: true }).waitFor();
    return { page, state };
}

test("navegação inclui Devoluções no grupo Vendas", async () => {
    const source = await readFile(new URL("../src/routes/navigation.tsx", import.meta.url), "utf8");
    assert.match(source, /caminho: "devolucoes"/);
    assert.match(source, /id: "devolucoes", rota: rotasInternas\.find\(r => r\.caminho === "devolucoes"\)/);
});

test("consulta filtra e pagina pelo servidor e abre detalhe histórico", async t => {
    const { page, state } = await abrir(t);
    await page.getByRole("row").filter({ hasText: "Embalagem violada" }).waitFor();
    const paginaUm = page.waitForResponse(response => {
        const requestUrl = new URL(response.url());
        return requestUrl.pathname === "/devolucoes" && requestUrl.searchParams.get("page") === "1";
    });
    await page.getByRole("button", { name: "Próxima página" }).click();
    await paginaUm;
    assert.equal(state.requests.filter(r => r.path === "/devolucoes" && r.method === "GET").at(-1).params.page, "1");
    await page.getByLabel("Venda", { exact: true }).fill("77");
    await page.getByLabel("Data inicial").fill("2026-11-01");
    await page.getByLabel("Data final").fill("2026-11-09");
    await page.getByRole("button", { name: "Filtrar" }).click();
    await page.getByRole("row").filter({ hasText: "Embalagem violada" }).waitFor();
    const consulta = state.requests.filter(r => r.path === "/devolucoes" && r.method === "GET").at(-1);
    assert.deepEqual(consulta.params, { vendaId: "77", dataInicial: "2026-11-01", dataFinal: "2026-11-09", page: "0", size: "25", sort: "dataHora,desc" });
    await page.getByRole("button", { name: "Ver detalhe da devolução" }).click();
    const dialog = page.getByRole("dialog", { name: "Detalhe da devolução #12" });
    await dialog.getByText("Comprovante operacional — não fiscal.").waitFor();
    await dialog.getByText("Café moído").waitFor();
    await dialog.getByText("Gerente Loja").waitFor();
    await dialog.getByText(/Venda:/).waitFor();
    await dialog.getByText(/Data:/).waitFor();
    await dialog.getByText(/Reembolso:/).waitFor();
    await dialog.getByText("Avariado").waitFor();
});

test("pesquisa venda, seleciona quantidade fracionada sem enviar confirmação", async t => {
    const { page, state } = await abrir(t);
    await page.getByRole("button", { name: "Nova devolução" }).click();
    const dialog = page.getByRole("dialog", { name: "Preparar devolução" });
    await dialog.getByLabel("Número da venda original").fill("77");
    await dialog.getByRole("button", { name: "Consultar venda" }).click();
    await dialog.getByText("Café moído", { exact: true }).waitFor();
    await dialog.getByText("disponível 0,75", { exact: false }).waitFor();
    await dialog.getByRole("checkbox", { name: "Selecionar Café moído para devolução" }).check();
    const quantidade = dialog.getByRole("textbox", { name: "Quantidade" });
    await quantidade.fill("0,500");
    assert.equal(await quantidade.inputValue(), "0,500");
    await quantidade.fill("0,751");
    assert.equal(await quantidade.inputValue(), "0,500");
    await dialog.getByText(/nenhuma devolu.*registrada/i).waitFor();
    assert.equal(state.requests.some(r => r.method === "POST"), false);
});

test("bloqueio comercial permanece claro e não aparenta consulta vazia no mobile", async t => {
    const { page, state } = await abrir(t, { erroBloqueio: true, viewport: { width: 390, height: 844 } });
    await page.getByText("Devoluções aguardam liberação comercial.").waitFor();
    assert.equal(await page.getByRole("row").count(), 0);
    assert.equal(await page.getByRole("button", { name: "Tentar novamente" }).count(), 0);
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
    await page.getByRole("button", { name: "Nova devolução" }).click();
    const dialog = page.getByRole("dialog", { name: "Preparar devolução" });
    await dialog.getByLabel("Número da venda original").fill("77");
    await dialog.getByRole("button", { name: "Consultar venda" }).click();
    await dialog.getByText("Validação fiscal e autorização são necessárias.").waitFor();
    assert.equal(state.requests.some(r => r.method === "POST"), false);
});


test("confirma com sessao do operador, motivo, condicao, UUID e exibe o comprovante", async t => {
    const { page, state } = await abrir(t, { viewport: { width: 390, height: 844 } });
    await page.getByRole("button", { name: "Nova devolu\u00e7\u00e3o" }).click();
    const form = page.getByRole("dialog", { name: "Preparar devolu\u00e7\u00e3o" });
    await form.getByLabel("N\u00famero da venda original").fill("77");
    await form.getByRole("button", { name: "Consultar venda" }).click();
    await form.getByText("Caf\u00e9 mo\u00eddo", { exact: true }).waitFor();
    await form.getByLabel("Sess\u00e3o atual de Caixa").waitFor();
    await form.getByRole("checkbox", { name: "Selecionar Caf\u00e9 mo\u00eddo para devolu\u00e7\u00e3o" }).check();
    await form.getByRole("textbox", { name: "Quantidade" }).fill("0,500");
    await form.getByLabel("Condi\u00e7\u00e3o do produto").click();
    await page.getByRole("option", { name: "Avariado" }).click();
    await form.getByLabel("Motivo da devolu\u00e7\u00e3o").fill("Embalagem violada");
    await form.getByRole("button", { name: "Revisar devolu\u00e7\u00e3o" }).click();
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
    const confirmacao = page.getByRole("dialog", { name: "Confirmar devolu\u00e7\u00e3o da venda #77?" });
    await confirmacao.getByRole("alert").waitFor();
    assert.ok((await confirmacao.getByRole("alert").innerText()).includes("5,00"));
    assert.equal(state.posts.length, 0);
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
    await confirmacao.getByRole("button", { name: "Confirmar devolução" }).click();
    await page.getByRole("dialog", { name: "Detalhe da devolu\u00e7\u00e3o #12" }).waitFor();
    assert.equal(state.posts.length, 1);
    assert.deepEqual(state.posts[0].body, { vendaId: 77, sessaoCaixaId: 15, motivo: "Embalagem violada",
        itens: [{ itemVendaId: 901, quantidade: "0.5", condicao: "AVARIADO" }],
        valorReembolso: 5, meioReembolso: "DINHEIRO", valorCredito: 0 });
    assert.match(state.posts[0].headers["idempotency-key"], /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i);
    await page.getByText("Comprovante operacional \u2014 n\u00e3o fiscal.").waitFor();
});

test("retentativa de resposta incerta reutiliza UUID e payload persistidos", async t => {
    const { page, state } = await abrir(t);
    state.falharPostUmaVez = true;
    await page.getByRole("button", { name: "Nova devolu\u00e7\u00e3o" }).click();
    const form = page.getByRole("dialog", { name: "Preparar devolu\u00e7\u00e3o" });
    await form.getByLabel("N\u00famero da venda original").fill("77");
    await form.getByRole("button", { name: "Consultar venda" }).click();
    await form.getByRole("checkbox", { name: "Selecionar Caf\u00e9 mo\u00eddo para devolu\u00e7\u00e3o" }).check();
    await form.getByLabel("Condi\u00e7\u00e3o do produto").click();
    await page.getByRole("option", { name: "Pr\u00f3prio para revenda" }).click();
    await form.getByLabel("Motivo da devolu\u00e7\u00e3o").fill("Erro na compra");
    await form.getByRole("button", { name: "Revisar devolu\u00e7\u00e3o" }).click();
    const confirmacao = page.getByRole("dialog", { name: "Confirmar devolu\u00e7\u00e3o da venda #77?" });
    await confirmacao.getByRole("button", { name: "Confirmar devolução" }).click();
    await confirmacao.getByRole("button", { name: "Tentar novamente" }).waitFor();
    assert.equal(await page.getByRole("dialog", { name: "Detalhe da devolu\u00e7\u00e3o #12" }).count(), 0);
    await confirmacao.getByRole("button", { name: "Voltar" }).click();
    await form.getByRole("button", { name: "Fechar" }).click();
    await page.getByRole("button", { name: "Nova devolu\u00e7\u00e3o" }).click();
    const retomada = page.getByRole("dialog", { name: "Preparar devolu\u00e7\u00e3o" });
    await retomada.getByRole("button", { name: "Revisar tentativa salva" }).waitFor();
    await retomada.getByRole("button", { name: "Revisar tentativa salva" }).click();
    const confirmacaoRetomada = page.getByRole("dialog", { name: "Confirmar devolu\u00e7\u00e3o da venda #77?" });
    await confirmacaoRetomada.getByRole("button", { name: "Confirmar devolução" }).click();
    await page.getByRole("dialog", { name: "Detalhe da devolu\u00e7\u00e3o #12" }).waitFor();
    await page.getByRole("dialog", { name: "Detalhe da devolu\u00e7\u00e3o #12" }).waitFor();
    assert.equal(state.posts.length, 2);
    assert.equal(state.posts[0].headers["idempotency-key"], state.posts[1].headers["idempotency-key"]);
    assert.deepEqual(state.posts[0].body, state.posts[1].body);
});

test("operador comum nao pode confirmar devolucao", async t => {
    const { page, state } = await abrir(t, { perfil: "OPERADOR" });
    await page.getByRole("button", { name: "Nova devolu\u00e7\u00e3o" }).click();
    const dialog = page.getByRole("dialog", { name: "Preparar devolu\u00e7\u00e3o" });
    await dialog.getByText("A confirma\u00e7\u00e3o de devolu\u00e7\u00f5es \u00e9 restrita a ADMIN e GERENTE.").waitFor();
    await dialog.getByLabel("N\u00famero da venda original").fill("77");
    await dialog.getByRole("button", { name: "Consultar venda" }).click();
    await dialog.getByText("Caf\u00e9 mo\u00eddo", { exact: true }).waitFor();
    await dialog.getByRole("checkbox", { name: "Selecionar Caf\u00e9 mo\u00eddo para devolu\u00e7\u00e3o" }).check();
    assert.equal(await dialog.getByRole("button", { name: "Revisar devolu\u00e7\u00e3o" }).isDisabled(), true);
    assert.equal(state.posts.length, 0);
});

test("conflito do backend nao mostra sucesso e oferece correcao", async t => {
    const { page, state } = await abrir(t, { erroPostStatus: 409 });
    await page.getByRole("button", { name: "Nova devolu\u00e7\u00e3o" }).click();
    const form = page.getByRole("dialog", { name: "Preparar devolu\u00e7\u00e3o" });
    await form.getByLabel("N\u00famero da venda original").fill("77");
    await form.getByRole("button", { name: "Consultar venda" }).click();
    await form.getByRole("checkbox", { name: "Selecionar Caf\u00e9 mo\u00eddo para devolu\u00e7\u00e3o" }).check();
    await form.getByLabel("Condi\u00e7\u00e3o do produto").click();
    await page.getByRole("option", { name: "Avariado" }).click();
    await form.getByLabel("Motivo da devolu\u00e7\u00e3o").fill("Embalagem avariada");
    await form.getByRole("button", { name: "Revisar devolu\u00e7\u00e3o" }).click();
    const confirmacao = page.getByRole("dialog", { name: "Confirmar devolu\u00e7\u00e3o da venda #77?" });
    await confirmacao.getByRole("button", { name: "Confirmar devolução" }).click();
    await confirmacao.getByText("Conflito: saldo de caixa insuficiente.").waitFor();
    assert.equal(state.posts.length, 1);
    assert.equal(await page.getByRole("dialog", { name: "Detalhe da devolu\u00e7\u00e3o #12" }).count(), 0);
    assert.equal(await confirmacao.getByRole("button", { name: "Tentar novamente" }).count(), 0);
});

test("devolucoes desativadas ficam fora das rotas e do menu", async () => {
    const vite = await createServer({
        cacheDir: "node_modules/.vite-devolucoes-desativadas",
        appType: "custom",
        server: { middlewareMode: true },
        define: { "import.meta.env.VITE_DEVOLUCOES_ATIVADAS": JSON.stringify("false") },
    });
    try {
        const { menuPrincipal, rotasInternas } = await vite.ssrLoadModule("/src/routes/navigation.tsx");
        assert.equal(rotasInternas.some(rota => rota.caminho === "devolucoes"), false);
        assert.equal(menuPrincipal.flatMap(item => item.filhos).some(item => item.id === "devolucoes"), false);
    } finally {
        await vite.close();
    }
});
