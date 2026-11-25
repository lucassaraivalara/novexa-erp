import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";
import { chromium } from "@playwright/test";

let server, browser, url;
const cors = { "access-control-allow-origin": "*", "access-control-allow-headers": "*", "access-control-allow-methods": "GET,OPTIONS" };
const resumo = { id: 401, vendaId: 30, dataHora: "2026-11-10T13:45:00", operador: "Gerente Loja",
    motivo: "Embalagem avariada", valorReembolso: 5.25 };
const detalheDevolucao = { ...resumo, valorAbatimento: 0, valorRestauracao: 0, valorCredito: 0, componentes: [],
    sessaoCaixaId: 15, movimentacaoCaixaId: 82, comprovanteNaoFiscal: true,
    itens: [{ itemVendaId: 901, nomeProduto: "Café moído", quantidade: 0.5, condicao: "AVARIADO",
        valorElegivel: 5.25, movimentacaoEstoqueId: null }] };
const fixture = `
import React from 'react';
import { createRoot } from 'react-dom/client';
import { CssBaseline, ThemeProvider } from '@mui/material';
import { MemoryRouter } from 'react-router-dom';
import CentralVendas from '/src/pages/Vendas/CentralVendas.tsx';
import theme from '/src/theme/theme.ts';
createRoot(document.getElementById('root')).render(React.createElement(ThemeProvider, { theme },
 React.createElement(CssBaseline), React.createElement(MemoryRouter, { initialEntries: ['/vendas'] }, React.createElement(CentralVendas))));
`;

before(async () => {
    server = await createServer({ cacheDir: "node_modules/.vite-central-vendas-devolucoes-tests",
        server: { host: "127.0.0.1", port: 0, hmr: false },
        plugins: [{ name: "central-vendas-devolucoes-fixture",
            resolveId(id) { if (id === "/fixture-central-devolucoes.js") return "\0fixture-central-devolucoes.js"; },
            load(id) { if (id === "\0fixture-central-devolucoes.js") return fixture; },
            configureServer(vite) { vite.middlewares.use("/__central-devolucoes", async (_req, res) => {
                res.setHeader("Content-Type", "text/html");
                res.end(await vite.transformIndexHtml("/__central-devolucoes", '<div id="root"></div><script type="module" src="/fixture-central-devolucoes.js"></script>'));
            }); },
        }],
    });
    await server.listen();
    url = `http://127.0.0.1:${server.httpServer.address().port}/__central-devolucoes`;
    browser = await chromium.launch({ headless: true });
});
after(async () => { await browser?.close(); await server?.close(); });

async function abrir(t, options = {}) {
    const page = await browser.newPage({ viewport: { width: 1440, height: 1000 } });
    page.setDefaultTimeout(8000);
    t.after(() => page.close());
    const estado = { requests: [], bloqueada: false, semDevolucoes: false, ...options };
    await page.addInitScript(() => localStorage.setItem("novexa-auth", JSON.stringify({ token: "fixture-token",
        id: 55, perfil: "ADMIN", empresa: { id: 1 } })));
    await page.route("http://localhost:8080/**", async route => {
        const request = route.request(), parsed = new URL(request.url());
        if (request.method() === "OPTIONS") return route.fulfill({ status: 204, headers: cors });
        const params = Object.fromEntries(parsed.searchParams);
        estado.requests.push({ path: parsed.pathname, method: request.method(), params, headers: request.headers() });
        let status = 200, data;
        if (parsed.pathname === "/vendas" && request.method() === "GET") data = { items: [{ id: 30, dataHora: "2026-11-09T12:00:00",
            nomeCliente: "Consumidor final", clienteId: null, total: 200, status: "FATURADA", sessaoCaixaId: 4 }], page: 0, size: 25, totalItems: 1, totalPages: 1 };
        else if (parsed.pathname === "/vendas/30" && request.method() === "GET") data = { id: 30, dataHora: "2026-11-09T12:00:00",
            subtotal: 200, desconto: 0, total: 200, formaPagamento: "DINHEIRO", valorRecebido: 200, troco: 0,
            clienteId: null, entrega: null, observacoes: null, itens: [], status: "FATURADA", sessaoCaixaId: 4, contasReceber: [] };
        else if (parsed.pathname === "/vendas/30/pagamentos" && request.method() === "GET") data = [{ id: 9, vendaId: 30,
            formaPagamento: "DINHEIRO", valor: 200, status: "REGISTRADO", configuracaoNomeExibicao: "Dinheiro",
            configuracaoTipo: "DINHEIRO", configuracaoContaFinanceiraDestinoNome: null, confirmadoFinanceiramente: true,
            dataConfirmacaoFinanceira: null, usuarioConfirmacaoFinanceiraId: null, movimentacaoFinanceiraId: null }];
        else if (parsed.pathname === "/devolucoes" && request.method() === "GET") {
            if (estado.bloqueada) { status = 423; data = "Devoluções aguardam validação fiscal e autorização."; }
            else data = { items: estado.semDevolucoes ? [] : [resumo], page: Number(params.page), size: Number(params.size),
                totalItems: estado.semDevolucoes ? 0 : 1, totalPages: estado.semDevolucoes ? 0 : 1 };
        } else if (parsed.pathname === "/devolucoes/401" && request.method() === "GET") data = detalheDevolucao;
        else throw new Error(`HTTP inesperado: ${request.method()} ${parsed.pathname}`);
        return route.fulfill({ status, headers: cors, contentType: typeof data === "string" ? "text/plain" : "application/json",
            body: typeof data === "string" ? data : JSON.stringify(data) });
    });
    await page.goto(url);
    await page.getByText("Consumidor final", { exact: true }).waitFor();
    return { page, estado };
}

test("Central mostra histórico vinculado e abre comprovante sem alterar venda ou faturamento", async t => {
    const { page, estado } = await abrir(t);
    await page.getByRole("button", { name: "Visualizar detalhes", exact: true }).click();
    const venda = page.getByRole("dialog", { name: "Venda #30" });
    const historico = venda.getByRole("table", { name: "Histórico de devoluções da venda 30" });
    await historico.getByText("Devolução #401").waitFor();
    await historico.getByText("10/11/2026", { exact: false }).waitFor();
    await historico.getByText("Confirmada").waitFor();
    assert.ok((await historico.innerText()).includes("5,25"));
    const consulta = estado.requests.find(r => r.path === "/devolucoes" && r.method === "GET");
    assert.deepEqual(consulta.params, { vendaId: "30", page: "0", size: "10", sort: "dataHora,desc" });
    assert.equal(consulta.headers.authorization, "Bearer fixture-token");
    assert.equal(estado.requests.filter(r => r.path === "/devolucoes" && r.method === "GET").length, 1);
    assert.equal(estado.requests.some(r => r.method === "POST" && r.path === "/devolucoes"), false);

    await historico.getByRole("button", { name: "Abrir comprovante da devolução 401" }).click();
    const comprovante = page.getByRole("dialog", { name: "Comprovante operacional não fiscal · devolução #401" });
    await comprovante.getByText("Café moído").waitFor();
    await comprovante.getByText("0,5", { exact: true }).waitFor();
    await comprovante.getByText("Avariado").waitFor();
    await comprovante.getByText("Gerente Loja").waitFor();
    assert.ok((await comprovante.innerText()).includes("5,25"));
    await comprovante.getByRole("button", { name: "Fechar" }).click();
    await venda.getByText("Faturada", { exact: true }).waitFor();
    assert.ok((await venda.innerText()).includes("200,00"));
    assert.equal(estado.requests.filter(r => r.path === "/devolucoes/401" && r.method === "GET").length, 1);
});

test("venda sem devoluções mostra estado vazio e preserva FATURADA", async t => {
    const { page, estado } = await abrir(t, { semDevolucoes: true });
    await page.getByRole("button", { name: "Visualizar detalhes", exact: true }).click();
    const venda = page.getByRole("dialog", { name: "Venda #30" });
    await venda.getByText("Nenhuma devolução registrada", { exact: true }).waitFor();
    await venda.getByText("Faturada", { exact: true }).waitFor();
    assert.equal(estado.requests.some(r => r.path === "/devolucoes/401"), false);
    assert.equal(estado.requests.some(r => r.method === "POST" && r.path === "/devolucoes"), false);
});

test("bloqueio comercial não é confundido com ausência de devoluções", async t => {
    const { page, estado } = await abrir(t, { bloqueada: true });
    await page.getByRole("button", { name: "Visualizar detalhes", exact: true }).click();
    const historico = page.getByRole("alert");
    await historico.getByText("Devoluções aguardam validação fiscal e autorização.").waitFor();
    assert.equal(await historico.getByText("Nenhuma devolução registrada", { exact: true }).count(), 0);
    assert.equal(estado.requests.some(r => r.path === "/devolucoes/401"), false);
});
