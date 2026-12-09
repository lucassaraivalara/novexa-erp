import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { readFile, mkdir } from "node:fs/promises";
import { createServer } from "vite";
import { chromium, expect } from "@playwright/test";

let server, browser, url, api, service, utils;
const base = "/financeiro/contas-receber";
const cors = { "access-control-allow-origin": "*", "access-control-allow-headers": "*", "access-control-allow-methods": "*" };
const cliente = { id: 8, nome: "Maria Oliveira", cpfCnpj: "02360684663", ativo: true };
const banco = { id: 3, nome: "Banco principal", tipo: "BANCO", saldoAtual: 1000, ativo: true };
const conta = (id = 1, extras = {}) => ({ id, cliente, vendaId: null, descricao: "Venda manual de outubro", valorOriginal: 100,
    valorRecebido: 0, saldo: 100, dataEmissao: "2026-10-01", dataVencimento: "2026-10-20", status: "PENDENTE", origem: "MANUAL",
    numeroParcela: 1, totalParcelas: 1, observacao: "Entrega realizada", dataCriacao: "2026-10-06T10:00:00",
    dataAtualizacao: "2026-10-06T10:00:00", recebimentos: [], ...extras });
const movimento = (id, valor, extras = {}) => ({ id, valor, contaFinanceiraId: banco.id, contaFinanceiraNome: banco.nome,
    tipo: "ENTRADA", origem: "CONTA_RECEBER", contaReceberId: 1, dataMovimento: "2026-10-06", dataCriacao: "2026-10-06T11:00:00",
    usuarioNome: "Gestora", estornada: false, observacao: null, ...extras });
const resumo = { vencidas: { total: 120, quantidade: 2 }, seteDias: { total: 100, quantidade: 1 },
    trintaDias: { total: 210, quantidade: 3 }, emAberto: { total: 330, quantidade: 5 }, recebidasMes: { total: 60, quantidade: 2 } };

before(async () => {
    server = await createServer({ optimizeDeps: { include: ["@mui/icons-material/MoreVertRounded", "@mui/icons-material/VisibilityOutlined", "@mui/icons-material/EditOutlined", "@mui/icons-material/CancelOutlined", "@mui/icons-material/UndoRounded"] }, cacheDir: "node_modules/.vite-contas-receber-tests", server: { host: "127.0.0.1", port: 0, hmr: false },
        plugins: [{ name: "contas-receber-fixture",
            resolveId(id) { if (id === "/receber-fixture.js") return "\0receber-fixture.js"; },
            load(id) { if (id === "\0receber-fixture.js") return `
                import React from 'react'; import {createRoot} from 'react-dom/client';
                import {BrowserRouter} from 'react-router-dom'; import {ThemeProvider,CssBaseline} from '@mui/material';
                import theme from '/src/theme/theme.ts'; import AppRoutes from '/src/routes/AppRoutes.tsx';
                createRoot(document.getElementById('root')).render(React.createElement(ThemeProvider,{theme},
                    React.createElement(CssBaseline),React.createElement(BrowserRouter,null,React.createElement(AppRoutes))));`; },
            configureServer(vite) { vite.middlewares.use(async (req, res, next) => {
                if (!["/financeiro/contas-receber", "/dashboard", "/vendas"].includes(req.url.split("?")[0])) return next();
                res.setHeader("Content-Type", "text/html");
                res.end(await vite.transformIndexHtml(req.url, '<div id="root"></div><script type="module" src="/receber-fixture.js"></script>'));
            }); },
        }],
    });
    ({ default: api } = await server.ssrLoadModule("/src/services/api.ts"));
    service = await server.ssrLoadModule("/src/services/contaReceberService.ts");
    utils = await server.ssrLoadModule("/src/pages/Financeiro/contaReceberUtils.ts");
    await server.listen(); url = `http://127.0.0.1:${server.httpServer.address().port}`;
    browser = await chromium.launch({ headless: true });
});
after(async () => { await browser?.close(); await server?.close(); });

async function esperar(fn) {
    for (let i = 0; i < 160 && !fn(); i++) await new Promise(r => setTimeout(r, 25));
    assert.ok(fn(), "Request esperado não chegou");
}
async function ordenarListagem(page, campo) {
    await page.locator("[data-app-table]").getByRole("button", { name: new RegExp(`^${campo}`) }).click();
}
async function abrir(extras = {}, viewport = { width: 1440, height: 1000 }, opcoes = {}) {
    const estado = { conta: conta(1, extras), requests: [], falhaBaixa: false, falhaAcao: false, keys: new Set(), falhaStatus: 503, ...opcoes };
    const page = await browser.newPage({ viewport }); page.setDefaultTimeout(10000);
    // A fixture vence em 20/10; o calendário do computador não deve mudar os estados esperados.
    await page.clock.setFixedTime(new Date("2026-10-20T15:00:00Z"));
    const errors = []; page.on("pageerror", e => errors.push(e.message));
    await page.context().addInitScript(() => localStorage.setItem("novexa-auth", JSON.stringify({ token: "teste", perfil: "ADMIN", usuarioId: 2,
        nome: "Gestora", empresa: { id: 1, nomeFantasia: "Loja de teste" } })));
    await page.context().route("http://localhost:8080/**", async route => {
        const req = route.request(), u = new URL(req.url());
        if (req.method() === "OPTIONS") return route.fulfill({ status: 204, headers: cors });
        const params = Object.fromEntries(u.searchParams), body = req.postDataJSON();
        estado.requests.push({ method: req.method(), path: u.pathname, params, body });
        let data, status = 200;
        if (u.pathname === `${base}/pagina`) {
            if (estado.atrasoListagem) await new Promise(r => setTimeout(r, estado.atrasoListagem));
            if (estado.falhaListagem) { status = 400; data = "Requisicao invalida."; }
            else data = { items: estado.vazio ? [] : estado.contas ?? [{ ...estado.conta, recebimentos: [] }], page: Number(params.page),
                size: Number(params.size), totalItems: estado.vazio ? 0 : 63, totalPages: estado.vazio ? 0 : 3 };
        } else if (u.pathname === `${base}/resumo`) {
            if (estado.falhaResumo) { status = 400; data = "Requisicao invalida."; }
            else { if (estado.atrasoResumo) await new Promise(r => setTimeout(r, estado.atrasoResumo)); data = estado.resumo ?? resumo; }
        }
        else if (u.pathname === "/clientes/buscar") {
            if (params.termo === "antiga") await new Promise(r => setTimeout(r, 1000));
            data = [{ ...cliente, nome: params.termo === "antiga" ? "Resposta antiga" : "Cliente remoto", ativo: params.termo !== "historico" }];
        } else if (u.pathname === "/clientes/8") data = cliente;
        else if (u.pathname === "/financeiro/contas-financeiras/pagina") data = { items: estado.destinos ?? [params.termo === "Secundário"
            ? { ...banco, id: 4, nome: "Banco secundário" } : banco], page: 0, size: 10, totalItems: 1, totalPages: 1 };
        else if (u.pathname === base && req.method() === "POST") { data = { ...conta(2), ...body }; }
        else if (u.pathname === `${base}/1` && req.method() === "PUT") { estado.conta = { ...estado.conta, ...body }; data = estado.conta; }
        else if (u.pathname === `${base}/1`) data = estado.conta;
        else if (u.pathname === `${base}/1/receber`) {
            if (estado.falhaBaixa && estado.falhaBaixa !== "aposCommit") { status = estado.falhaStatus; data = { detail: "Resposta temporariamente indisponível." }; }
            else if (estado.keys.has(body.chaveRequisicao)) data = estado.conta;
            else { const recebidos = estado.conta.valorRecebido + body.valor;
                estado.keys.add(body.chaveRequisicao);
                estado.conta = { ...estado.conta, valorRecebido: recebidos, saldo: 100 - recebidos,
                    status: recebidos === 100 ? "RECEBIDA" : "PARCIAL",
                    recebimentos: [...estado.conta.recebimentos, movimento(estado.conta.recebimentos.length + 10, body.valor,
                        { contaFinanceiraId: body.contaFinanceiraId })] }; data = estado.conta;
                if (estado.falhaBaixa === "aposCommit") { status = 503; data = { detail: "Resposta temporariamente indisponível." }; }
            }
        } else if (/\/recebimentos\/\d+\/estornar$/.test(u.pathname)) {
            if (estado.falhaAcao) { status = 409; data = { detail: "Saldo insuficiente para estornar." }; }
            else { const id = Number(u.pathname.split("/").at(-2)); const m = estado.conta.recebimentos.find(m => m.id === id);
                estado.conta = { ...estado.conta, valorRecebido: estado.conta.valorRecebido - m.valor,
                    saldo: estado.conta.saldo + m.valor, status: estado.conta.valorRecebido - m.valor === 0 ? "PENDENTE" : "PARCIAL",
                    recebimentos: estado.conta.recebimentos.map(mov => mov.id === id ? { ...mov, estornada: true, motivoEstorno: body.motivoEstorno,
                        dataEstorno: "2026-10-06T12:00:00", usuarioEstornoNome: "Gestora" } : mov) }; data = estado.conta; }
        } else if (u.pathname === `${base}/1/cancelar`) { estado.conta = { ...estado.conta, status: "CANCELADA" }; data = estado.conta; }
        else if (u.pathname === "/dashboard/resumo") data = { faturamentoHoje: 420, quantidadeVendasHoje: 6, ticketMedioHoje: 70,
            quantidadeProdutosEstoqueBaixo: 0, quantidadeClientesAtivos: 15, sessoesCaixaAbertas: [] };
        else if (u.pathname === "/vendas") data = { items: [], page: 0, size: 5, totalItems: 0, totalPages: 0 };
        else if (u.pathname === "/vendas/123") data = { id: 123, dataHora: "2026-10-01T10:00:00", clienteId: cliente.id,
            status: "FATURADA", total: 150, subtotal: 150, desconto: 0, troco: 0, itens: [],
            contasReceber: [estado.conta] };
        else if (u.pathname === "/vendas/123/pagamentos") data = [{ id: 1, vendaId: 123, formaPagamento: "DINHEIRO", valor: 50,
            status: "REGISTRADO", configuracaoNomeExibicao: "Dinheiro" }];
        else if (u.pathname === "/estoque") data = { items: [], page: 0, size: 5, totalItems: 0, totalPages: 0 };
        else { status = 404; data = { detail: `HTTP inesperado: ${u.pathname}` }; }
        await route.fulfill({ status, headers: cors, contentType: "application/json", body: JSON.stringify(data) });
    });
    await page.goto(`${url}/financeiro/contas-receber`);
    if (estado.falhaListagem) await page.getByText("Listagem de contas: Requisicao invalida.", { exact: true }).waitFor();
    else if (estado.vazio) await page.getByText("Nenhuma conta a receber cadastrada.", { exact: true }).waitFor();
    else await page.getByText(estado.conta.descricao, { exact: true }).first().waitFor();
    if (viewport.width >= 600 && !opcoes.filtrosRecolhidos) await page.getByRole("button", { name: /Mais filtros/ }).click();
    return { page, estado, errors };
}
const chamadas = (e, path) => e.requests.filter(r => r.path === path);
async function detalhe(page) { await page.getByRole("button", { name: "Consultar histórico", exact: true }).click(); await page.getByText("Histórico de recebimentos", { exact: true }).waitFor(); }
async function abrirBaixa(page) { await page.getByRole("button", { name: "Receber", exact: true }).first().click();
    await page.getByRole("dialog", { name: "Receber conta" }).waitFor(); }
async function escolherDestino(page) { const campo = page.getByRole("combobox", { name: "Conta de destino" });
    await campo.fill("Banco"); await page.getByRole("option", { name: banco.nome, exact: true }).click(); }

test("services usam contrato real, paginação, detalhe, resumo e estorno específico sem tenant no payload", async () => {
    globalThis.localStorage = { getItem: () => JSON.stringify({ token: "jwt", empresa: { id: 1 } }) };
    const requests = []; api.defaults.adapter = async config => { requests.push(config); return { config, data: {}, status: 200, statusText: "OK", headers: {} }; };
    const params = { page: 2, size: 25, sort: "dataVencimento,desc", clienteId: 8, termo: "Maria", status: "PARCIAL", vencimentoDe: "2026-10-01" };
    const signal = new AbortController().signal;
    await service.listarContasReceber(params, signal); await service.resumirContasReceber(signal); await service.buscarContaReceber(1, signal);
    const input = { clienteId: 8, descricao: "Conta", valorOriginal: 100, dataEmissao: null, dataVencimento: "2026-10-20", numeroParcela: 1, totalParcelas: 1, observacao: null };
    await service.salvarContaReceber(input); await service.salvarContaReceber(input, 1);
    await service.receberConta(1, { contaFinanceiraId: 3, valor: 40, dataRecebimento: "2026-10-06", observacao: null, chaveRequisicao: "uuid" });
    await service.estornarRecebimentoConta(1, 10, "Correção"); await service.cancelarContaReceber(1);
    assert.deepEqual(requests.map(r => [r.method, r.url]), [["get", `${base}/pagina`], ["get", `${base}/resumo`], ["get", `${base}/1`],
        ["post", base], ["put", `${base}/1`], ["post", `${base}/1/receber`], ["post", `${base}/1/recebimentos/10/estornar`], ["post", `${base}/1/cancelar`]]);
    assert.deepEqual(requests[0].params, params); assert.equal(requests[0].signal, signal);
    assert.deepEqual(JSON.parse(requests[6].data), { motivoEstorno: "Correção" });
    assert.ok(requests.every(r => r.headers.Authorization === "Bearer jwt" && !/empresaId|tenantId|vendaId/.test(r.data ?? "")));
});

test("filtros vazios chegam como undefined ao service e Axios omite os enums na URL", async () => {
    const requests = []; api.defaults.adapter = async config => { requests.push(config); return { config, data: {}, status: 200, statusText: "OK", headers: {} }; };
    await service.listarContasReceber({ page: 0, size: 25, sort: "dataVencimento,asc", status: undefined, origem: undefined });
    assert.equal(requests[0].params.status, undefined); assert.equal(requests[0].params.origem, undefined);
    const query = new URL(api.getUri(requests[0])).searchParams;
    assert.equal(query.has("status"), false); assert.equal(query.has("origem"), false);
});

test("Status Todos, Origem Todas e limpar filtros omitem enums e retornam à primeira página", async () => {
    const { page, estado } = await abrir();
    try {
        assert.equal(await page.getByRole("alert").count(), 0);
        await page.getByRole("combobox", { name: "Status", exact: true }).click();
        await page.getByRole("option", { name: "Parcial", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.status === "PARCIAL");
        await page.getByRole("combobox", { name: "Origem", exact: true }).click();
        await page.getByRole("option", { name: "Venda a prazo", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.origem === "VENDA_A_PRAZO");
        await page.getByRole("button", { name: "Próxima página" }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.page === "1");
        await page.getByRole("combobox", { name: "Status", exact: true }).click();
        await page.getByRole("option", { name: "Todos", exact: true }).click();
        await esperar(() => !Object.hasOwn(chamadas(estado, `${base}/pagina`).at(-1).params, "status"));
        assert.equal(chamadas(estado, `${base}/pagina`).at(-1).params.page, "0");
        await page.getByRole("combobox", { name: "Origem", exact: true }).click();
        await page.getByRole("option", { name: "Todas", exact: true }).click();
        await esperar(() => !Object.hasOwn(chamadas(estado, `${base}/pagina`).at(-1).params, "origem"));
        await page.getByRole("combobox", { name: "Status", exact: true }).click();
        await page.getByRole("option", { name: "Pendente", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.status === "PENDENTE");
        await page.getByRole("button", { name: "Limpar filtros" }).click();
        await esperar(() => !Object.hasOwn(chamadas(estado, `${base}/pagina`).at(-1).params, "status"));
        assert.deepEqual(chamadas(estado, `${base}/pagina`).at(-1).params, { page: "0", size: "25", sort: "dataVencimento,asc" });
        await page.getByRole("combobox", { name: "Itens por página", exact: true }).click();
        assert.deepEqual(await page.getByRole("option").allTextContents(), ["10", "25", "50"]);
    } finally { await page.close(); }
});

test("período invertido mostra validação inline sem request; período válido e igual seguem para o backend", async () => {
    const { page, estado } = await abrir();
    try {
        await page.getByLabel("Vencimento de", { exact: true }).fill("2026-10-20");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.vencimentoDe === "2026-10-20");
        const antes = chamadas(estado, `${base}/pagina`).length, resumos = chamadas(estado, `${base}/resumo`).length;
        await page.getByLabel("Vencimento até", { exact: true }).fill("2026-10-01");
        await page.getByText("O vencimento inicial deve ser anterior ou igual ao final.", { exact: true }).waitFor();
        await page.waitForTimeout(450);
        assert.equal(chamadas(estado, `${base}/pagina`).length, antes);
        assert.equal(chamadas(estado, `${base}/resumo`).length, resumos);
        assert.equal(await page.getByLabel("Vencimento até", { exact: true }).getAttribute("aria-invalid"), "true");
        await page.getByLabel("Vencimento até", { exact: true }).fill("2026-10-20");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.vencimentoAte === "2026-10-20");
        assert.equal(await page.getByText("O vencimento inicial deve ser anterior ou igual ao final.", { exact: true }).count(), 0);
        await page.getByLabel("Vencimento até", { exact: true }).fill("2026-10-31");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.vencimentoAte === "2026-10-31");
    } finally { await page.close(); }
});

for (const alvo of ["Resumo", "Listagem"]) test(`erro de ${alvo} permanece no próprio bloco e retry não repete a outra consulta`, async () => {
    const { page, estado } = await abrir({}, undefined, { [`falha${alvo}`]: true });
    try {
        const resumoBloco = page.getByRole("region", { name: "Resumo financeiro de contas a receber" });
        const listaBloco = page.getByRole("region", { name: "Listagem de contas a receber" });
        const falho = alvo === "Resumo" ? resumoBloco : listaBloco, normal = alvo === "Resumo" ? listaBloco : resumoBloco;
        await falho.getByRole("alert").waitFor(); assert.equal(await page.getByRole("alert").count(), 1);
        assert.equal(await normal.getByRole("alert").count(), 0);
        if (alvo === "Resumo") await normal.getByText(estado.conta.descricao, { exact: true }).waitFor();
        else await normal.getByText("Total em aberto", { exact: true }).waitFor();
        const outroPath = `${base}/${alvo === "Resumo" ? "pagina" : "resumo"}`, antes = chamadas(estado, outroPath).length;
        estado[`falha${alvo}`] = false;
        await falho.getByRole("button", { name: "Tentar novamente", exact: true }).click();
        await falho.getByRole("alert").waitFor({ state: "hidden" });
        assert.equal(chamadas(estado, outroPath).length, antes);
    } finally { await page.close(); }
});

test("duas consultas distintas falhando exibem contexto próprio, não duplicação do mesmo erro", async () => {
    const { page } = await abrir({}, undefined, { falhaResumo: true, falhaListagem: true });
    try {
        await page.getByText("Resumo financeiro: Requisicao invalida.", { exact: true }).waitFor();
        assert.deepEqual(await page.getByRole("alert").allTextContents(), ["Resumo financeiro: Requisicao invalida.Tentar novamente", "Listagem de contas: Requisicao invalida.Tentar novamente"]);
    } finally { await page.close(); }
});

test("empty state distingue ausência de cadastros de filtros sem resultado", async () => {
    const { page, estado } = await abrir({}, undefined, { vazio: true });
    try {
        await page.getByRole("textbox", { name: "Buscar descrição, cliente ou documento" }).fill("não existe");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.termo === "não existe");
        await page.getByText("Nenhuma conta encontrada com os filtros atuais.", { exact: true }).waitFor();
        await page.getByRole("button", { name: "Limpar filtros" }).click();
        await page.getByText("Nenhuma conta a receber cadastrada.", { exact: true }).waitFor();
    } finally { await page.close(); }
});

test("baixa informa original/recebido/saldo e consulta destinos ativos remotamente sem inventar restrição de tipo", async () => {
    const destinos = ["BANCO", "COFRE", "CARTEIRA_DIGITAL", "OUTROS", "CAIXA", "ADQUIRENTE"].map((tipo, i) => ({ ...banco, id: i + 3, nome: `Destino ${tipo}`, tipo }));
    const { page, estado } = await abrir({ valorRecebido: 40, saldo: 60, status: "PARCIAL" }, undefined, { destinos });
    try {
        await abrirBaixa(page);
        const dialog = page.getByRole("dialog", { name: "Receber conta" });
        await dialog.getByText(/Valor original:.*100,00/).waitFor(); await dialog.getByText(/Já recebido:.*40,00/).waitFor();
        await dialog.getByText(/Saldo a receber:.*60,00/).waitFor();
        assert.equal(await dialog.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).inputValue(), "60,00");
        await dialog.getByRole("combobox", { name: "Conta de destino" }).fill("Destino");
        await esperar(() => chamadas(estado, "/financeiro/contas-financeiras/pagina").at(-1)?.params.termo === "Destino");
        await page.getByRole("option", { name: "Destino BANCO", exact: true }).waitFor();
        assert.equal(await page.getByRole("option").count(), destinos.length);
        const request = chamadas(estado, "/financeiro/contas-financeiras/pagina").at(-1);
        assert.deepEqual(request.params, { page: "0", size: "10", sort: "nome,asc", ativo: "true", termo: "Destino" });
        assert.equal(chamadas(estado, "/financeiro/contas-financeiras").length, 0);
    } finally { await page.close(); }
});
test("valida valores e elegibilidade pelo detalhe, incluindo histórico totalmente estornado", () => {
    for (const v of ["0", "-1", "1,001", "", "abc"]) assert.equal(utils.valorMonetario(v), null);
    assert.equal(utils.valorMonetario("40,50"), 40.5); assert.equal(utils.podeEditarConta(conta()), true);
    assert.equal(utils.podeEditarConta(conta(1, { recebimentos: [movimento(10, 100, { estornada: true })] })), false);
    assert.equal(utils.podeCancelarConta(conta()), true);
    assert.equal(utils.podeCancelarConta(conta(1, { origem: "VENDA_A_PRAZO", vendaId: 123 })), false);
    assert.equal(utils.podeEditarConta(conta(1, { origem: "VENDA_A_PRAZO", vendaId: 123 })), false);
    assert.equal(utils.podeCancelarConta(conta(1, { valorRecebido: 40, status: "PARCIAL" })), false);
    assert.equal(utils.podeReceberConta(conta(1, { status: "RECEBIDA", saldo: 0 })), false);
});

test("link da Central abre a parcela da venda sem permitir editar ou cancelar individualmente", async () => {
    const { page } = await abrir({ origem: "VENDA_A_PRAZO", vendaId: 123 });
    try {
        await page.goto(`${url}/financeiro/contas-receber?contaId=1`);
        const detalhe = page.getByRole("dialog", { name: "Conta a receber #1", exact: true });
        await detalhe.waitFor();
        await detalhe.getByText("Esta conta é controlada pela venda de origem.", { exact: true }).waitFor();
        assert.equal(await detalhe.getByRole("button", { name: "Editar", exact: true }).count(), 0);
        assert.equal(await detalhe.getByRole("button", { name: "Cancelar conta", exact: true }).count(), 0);
    } finally { await page.close(); }
});

test("conta da venda abre a Central e parcela em novas abas preservando a consulta original", async () => {
    const { page, estado, errors } = await abrir({ origem: "VENDA_A_PRAZO", vendaId: 123 });
    try {
        const busca = page.getByRole("textbox", { name: "Buscar descrição, cliente ou documento", exact: true });
        await busca.fill("outubro");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.termo === "outubro");
        await detalhe(page);
        const link = page.getByRole("link", { name: "Ver venda #123", exact: true });
        assert.equal(await link.getAttribute("href"), "/vendas?vendaId=123");
        assert.equal(await link.getAttribute("target"), "_blank");
        const [venda] = await Promise.all([page.waitForEvent("popup"), link.click()]);
        await venda.waitForURL(`${url}/vendas?vendaId=123`);
        const dialog = venda.getByRole("dialog", { name: "Venda #123", exact: true });
        await dialog.getByRole("region", { name: "Resumo financeiro da venda" }).waitFor();
        assert.match(await dialog.innerText(), /Cliente:\s*Maria Oliveira/);
        assert.equal(chamadas(estado, "/vendas/123").length, 1);
        assert.equal(chamadas(estado, "/vendas/123/pagamentos").length, 1);
        const [parcela] = await Promise.all([venda.waitForEvent("popup"), dialog.getByRole("link", { name: "Ver em Contas a Receber", exact: true }).click()]);
        await parcela.waitForURL(`${url}${base}?contaId=1`);
        await parcela.getByText("Esta conta é controlada pela venda de origem.", { exact: true }).waitFor();
        await parcela.close();
        await dialog.getByRole("button", { name: "Fechar", exact: true }).click();
        await venda.waitForURL(`${url}/vendas`);
        await venda.close();
        await page.bringToFront();
        assert.equal(page.url(), `${url}${base}`);
        assert.equal(await page.getByText("Esta conta é controlada pela venda de origem.", { exact: true }).isVisible(), true);
        await page.getByRole("button", { name: "Fechar detalhe", exact: true }).click();
        await expect(busca).toHaveValue("outubro");
        assert.deepEqual(errors, []);
        assert.ok(estado.requests.every(r => r.method === "GET"));
    } finally { await page.close(); }
});

test("conta manual ou sem venda de origem não oferece link de venda", async () => {
    for (const extras of [{}, { origem: "MANUAL", vendaId: 123 }, { origem: "VENDA_A_PRAZO", vendaId: null }]) {
        const { page } = await abrir(extras);
        try {
            await detalhe(page);
            assert.equal(await page.getByRole("link", { name: /Ver venda/ }).count(), 0);
        } finally { await page.close(); }
    }
});
test("listagem/resumo reais, filtro remoto com inativos, sort e paginação server-side", async () => {
    const { page, estado } = await abrir(); try {
        assert.equal(chamadas(estado, "/clientes/opcoes").length, 0); assert.equal(chamadas(estado, "/clientes/buscar").length, 0);
        assert.deepEqual(chamadas(estado, `${base}/pagina`)[0].params, { page: "0", size: "25", sort: "dataVencimento,asc" });
        await page.getByRole("button", { name: "Próxima página" }).click(); await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.page === "1");
        const c = page.getByRole("combobox", { name: "Cliente", exact: true }); await c.fill("hi"); await page.waitForTimeout(100); await c.fill("historico");
        await page.getByRole("option", { name: /Cliente remoto.*inativo/ }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.clienteId === "8");
        assert.equal(chamadas(estado, `${base}/pagina`).at(-1).params.page, "0");
        assert.equal(chamadas(estado, "/clientes/buscar").at(-1).params.incluirInativos, "true");
        await page.getByRole("textbox", { name: "Buscar descrição, cliente ou documento", exact: true }).fill("outubro");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.termo === "outubro");
        await page.getByRole("combobox", { name: "Status", exact: true }).click(); await page.getByRole("option", { name: "Parcial", exact: true }).click();
        await page.getByLabel("Vencimento de", { exact: true }).fill("2026-10-01");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.vencimentoDe === "2026-10-01");
        await ordenarListagem(page, "Vencimento");
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.sort === "dataVencimento,desc");
        assert.equal(chamadas(estado, `${base}/pagina`).at(-1).params.status, "PARCIAL");
        await page.getByRole("button", { name: "Limpar filtros", exact: true }).click();
        await esperar(() => !chamadas(estado, `${base}/pagina`).at(-1).params.clienteId);
        assert.equal(await page.getByText("1–25 de 63", { exact: true }).count(), 1);
    } finally { await page.close(); }
});
test("resposta antiga de cliente não sobrescreve a busca nova", async () => {
    const { page, estado } = await abrir(); try {
        const c = page.getByRole("combobox", { name: "Cliente", exact: true }); await c.fill("antiga");
        await esperar(() => chamadas(estado, "/clientes/buscar").some(r => r.params.termo === "antiga"));
        await c.fill("nova"); await page.getByRole("option", { name: /Cliente remoto/ }).waitFor(); await page.waitForTimeout(1100);
        assert.equal(await page.getByRole("option", { name: /Resposta antiga/ }).count(), 0);
    } finally { await page.close(); }
});
test("cadastro manual e edição antes de baixa usam cliente remoto e campos reais", async () => {
    const { page, estado } = await abrir(); try {
        await page.getByRole("button", { name: "Nova conta", exact: true }).click();
        const dialog = page.getByRole("dialog", { name: "Nova conta a receber" });
        await dialog.getByRole("combobox", { name: "Cliente *", exact: true }).fill("Maria");
        await page.getByRole("option", { name: /Cliente remoto/ }).click();
        await dialog.getByRole("textbox", { name: "Descrição", exact: true }).fill("Serviço manual");
        await dialog.getByRole("textbox", { name: "Valor original (R$)", exact: true }).fill("100,00");
        await dialog.getByLabel("Vencimento").fill("2026-10-20");
        await dialog.getByRole("button", { name: "Salvar", exact: true }).click(); await dialog.waitFor({ state: "hidden" });
        assert.deepEqual(chamadas(estado, base)[0].body, { clienteId: 8, descricao: "Serviço manual", valorOriginal: 100,
            dataEmissao: null, dataVencimento: "2026-10-20", numeroParcela: 1, totalParcelas: 1, observacao: null });
        assert.equal(chamadas(estado, "/financeiro/movimentacoes-financeiras").length, 0);
        await detalhe(page); await page.getByRole("button", { name: "Editar", exact: true }).click();
        const edicao = page.getByRole("dialog", { name: "Editar conta a receber" });
        await edicao.getByRole("textbox", { name: "Descrição", exact: true }).fill("Descrição revisada");
        await edicao.getByRole("button", { name: "Salvar", exact: true }).click(); await edicao.waitFor({ state: "hidden" });
        assert.equal(chamadas(estado, `${base}/1`).find(r => r.method === "PUT").body.descricao, "Descrição revisada");
    } finally { await page.close(); }
});
test("duas baixas preservam histórico, usam saldo parcial e atualizam listagem/resumo/detalhe", async () => {
    const { page, estado } = await abrir(); try {
        await abrirBaixa(page); await escolherDestino(page);
        await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).fill("40");
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        await page.getByRole("dialog", { name: "Receber conta" }).waitFor({ state: "hidden" });
        await page.getByText("Parcial", { exact: true }).waitFor();
        const primeiro = chamadas(estado, `${base}/1/receber`)[0].body;
        assert.equal(primeiro.valor, 40); assert.equal(primeiro.contaFinanceiraId, 3); assert.match(primeiro.chaveRequisicao, /^[0-9a-f-]{36}$/);
        assert.ok(!Object.hasOwn(primeiro, "empresaId"));
        await abrirBaixa(page); assert.equal(await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).inputValue(), "60,00");
        await page.getByRole("combobox", { name: "Conta de destino" }).fill("Secundário");
        await page.getByRole("option", { name: "Banco secundário", exact: true }).click();
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        await page.getByRole("dialog", { name: "Receber conta" }).waitFor({ state: "hidden" });
        await page.getByText("Recebida", { exact: true }).waitFor();
        assert.equal(estado.conta.recebimentos.length, 2); assert.notEqual(chamadas(estado, `${base}/1/receber`)[1].body.chaveRequisicao, primeiro.chaveRequisicao);
        assert.equal(chamadas(estado, `${base}/1/receber`)[1].body.contaFinanceiraId, 4);
        assert.ok(chamadas(estado, `${base}/resumo`).length >= 3);
        await detalhe(page); assert.equal(await page.getByRole("button", { name: /^Estornar recebimento de/ }).count(), 2);
        assert.equal(await page.getByRole("button", { name: "Editar", exact: true }).count(), 0);
        assert.equal(await page.getByRole("button", { name: "Cancelar conta", exact: true }).count(), 0);
    } finally { await page.close(); }
});
test("recebimento inválido bloqueia envio e retry após 503/reload conserva UUID e payload", async () => {
    const { page, estado } = await abrir(); try {
        await abrirBaixa(page); await escolherDestino(page);
        await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).fill("101");
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        assert.equal(chamadas(estado, `${base}/1/receber`).length, 0);
        estado.falhaBaixa = "aposCommit"; await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).fill("40");
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).dblclick();
        await page.getByText("Resposta temporariamente indisponível.", { exact: true }).waitFor();
        assert.equal(chamadas(estado, `${base}/1/receber`).length, 1);
        const payload = chamadas(estado, `${base}/1/receber`)[0].body;
        assert.equal(await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).isDisabled(), true);
        await page.reload(); await page.getByText(estado.conta.descricao, { exact: true }).first().waitFor(); await abrirBaixa(page);
        assert.equal(await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).inputValue(), "40,00");
        estado.falhaBaixa = false; await page.getByRole("button", { name: "Tentar novamente", exact: true }).click();
        await page.getByRole("dialog", { name: "Receber conta" }).waitFor({ state: "hidden" });
        assert.deepEqual(chamadas(estado, `${base}/1/receber`)[1].body, payload);
        assert.equal(estado.conta.valorRecebido, 40); assert.equal(estado.conta.recebimentos.length, 1);
        assert.equal(await page.evaluate(() => sessionStorage.getItem("novexa-recebimento:1:1")), null);
    } finally { await page.close(); }
});
test("erros 403/409 permanecem no dialog sem falso sucesso e liberam correção dos dados", async () => {
    const { page, estado } = await abrir(); try {
        await abrirBaixa(page); await escolherDestino(page); estado.falhaBaixa = true; estado.falhaStatus = 403;
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        await page.getByText("Você não tem permissão para realizar esta operação.", { exact: true }).waitFor();
        assert.equal(await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).isDisabled(), false);
        estado.falhaStatus = 409; await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        await page.getByText("Resposta temporariamente indisponível.", { exact: true }).waitFor();
        assert.equal(estado.conta.valorRecebido, 0); assert.equal(await page.getByText("Recebimento registrado.", { exact: true }).count(), 0);
    } finally { await page.close(); }
});
test("tentativa antiga já estornada não é reutilizada para um novo recebimento", async () => {
    const key = "2fafcddb-ae80-4d13-880c-b6ea1e4a6a61";
    const { page, estado } = await abrir({ recebimentos: [movimento(10, 100, { estornada: true, chaveRequisicao: key })] });
    try {
        await page.evaluate(({ key, banco }) => sessionStorage.setItem("novexa-recebimento:1:1", JSON.stringify({ destino: banco,
            dados: { contaFinanceiraId: 3, valor: 100, dataRecebimento: "2026-10-06", observacao: null, chaveRequisicao: key } })), { key, banco });
        await abrirBaixa(page); await escolherDestino(page);
        assert.equal(await page.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true }).isDisabled(), false);
        await page.getByRole("button", { name: "Confirmar recebimento", exact: true }).click();
        await page.getByRole("dialog", { name: "Receber conta" }).waitFor({ state: "hidden" });
        assert.notEqual(chamadas(estado, `${base}/1/receber`)[0].body.chaveRequisicao, key);
    } finally { await page.close(); }
});
test("estorno identifica baixa, exige motivo, mostra conflito e preserva histórico", async () => {
    const { page, estado } = await abrir({ valorRecebido: 100, saldo: 0, status: "RECEBIDA", recebimentos: [movimento(10, 40), movimento(11, 60)] });
    try {
        await detalhe(page); await page.getByRole("region", { name: "Recebimento 11", exact: true }).getByRole("button", { name: /^Estornar recebimento de/ }).click();
        const dialog = page.getByRole("dialog", { name: "Estornar recebimento?" });
        await dialog.getByRole("button", { name: "Estornar recebimento", exact: true }).click();
        assert.equal(chamadas(estado, `${base}/1/recebimentos/11/estornar`).length, 0);
        await dialog.getByRole("textbox", { name: "Motivo do estorno", exact: true }).fill("Correção do recebimento");
        estado.falhaAcao = true; await dialog.getByRole("button", { name: "Estornar recebimento", exact: true }).click();
        await dialog.getByText("Saldo insuficiente para estornar.", { exact: true }).waitFor();
        estado.falhaAcao = false; await dialog.getByRole("button", { name: "Estornar recebimento", exact: true }).click(); await dialog.waitFor({ state: "hidden" });
        await page.getByText("Estornado", { exact: true }).waitFor(); assert.equal(estado.conta.valorRecebido, 40);
        assert.equal(estado.conta.recebimentos.length, 2); assert.equal(estado.conta.status, "PARCIAL");
        assert.equal(chamadas(estado, `${base}/1/recebimentos/11/estornar`)[0].body.motivoEstorno, "Correção do recebimento");
    } finally { await page.close(); }
});
test("histórico totalmente estornado não permite edição, mas permite cancelamento sem apagar baixas", async () => {
    const { page, estado } = await abrir({ recebimentos: [movimento(10, 100, { estornada: true })] }); try {
        await detalhe(page); assert.equal(await page.getByRole("button", { name: "Editar", exact: true }).count(), 0);
        await page.getByRole("button", { name: "Cancelar conta", exact: true }).click();
        const dialog = page.getByRole("dialog", { name: "Cancelar conta?" });
        await dialog.getByRole("button", { name: "Cancelar conta", exact: true }).click(); await dialog.waitFor({ state: "hidden" });
        assert.equal(chamadas(estado, `${base}/1/cancelar`).length, 1); assert.equal(estado.conta.recebimentos.length, 1);
        assert.equal(await page.getByRole("button", { name: "Cancelar conta", exact: true }).count(), 0);
        await page.getByRole("button", { name: "Fechar detalhe", exact: true }).click();
        assert.equal(await page.getByRole("button", { name: "Receber", exact: true }).last().isDisabled(), true);
    } finally { await page.close(); }
});
test("tela cancelada permanece consultável e não permite operações", async () => {
    const { page } = await abrir({ status: "CANCELADA" }); try {
        await detalhe(page);
        assert.equal(await page.getByRole("button", { name: "Editar", exact: true }).count(), 0);
        assert.equal(await page.getByRole("button", { name: "Cancelar conta", exact: true }).count(), 0);
        assert.equal(await page.getByRole("button", { name: /^Estornar recebimento de/ }).count(), 0);
    } finally { await page.close(); }
});
test("desktop/mobile seguem identidade atual sem overflow; screenshot comparativo com Dashboard", async () => {
    await mkdir("node_modules/.cache/contas-receber", { recursive: true });
    for (const width of [1440, 1024, 390]) {
        const { page, errors } = await abrir({}, { width, height: 1000 }); try {
            if (width < 600) await page.getByRole("navigation", { name: "Atalhos rápidos" }).getByRole("button", { name: "Mais", exact: true }).click();
            const nav = page.getByRole("navigation", { name: "Menu principal" });
            await nav.getByRole("button", { name: "Financeiro", exact: true }).click();
            const acesso = nav.getByRole("link", { name: "Contas a Receber", exact: true });
            await expect(acesso).toHaveAttribute("aria-current", "page");
            assert.equal(await acesso.getAttribute("href"), base);
            await page.keyboard.press("Escape");
            const estilos = await page.locator("[data-app-table]").evaluate(el => { const s = getComputedStyle(el); return { raio: s.borderRadius, fundo: s.backgroundColor }; });
            assert.equal(estilos.raio, "0px 0px 10px 10px"); assert.equal(estilos.fundo, "rgb(255, 255, 255)");
            assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
            await page.screenshot({ path: `node_modules/.cache/contas-receber/contas-${width}.png`, fullPage: true });
            await page.getByRole("button", { name: "Nova conta", exact: true }).click();
            const dialog = page.getByRole("dialog", { name: "Nova conta a receber" });
            const bounds = await dialog.boundingBox(); assert.ok(bounds.width <= width);
            await page.waitForTimeout(350);
            await page.screenshot({ path: `node_modules/.cache/contas-receber/cadastro-${width}.png`, fullPage: true });
            await dialog.getByRole("button", { name: "Cancelar", exact: true }).click();
            await page.goto(`${url}/dashboard`); await page.getByText("Faturamento hoje", { exact: true }).waitFor();
            await page.screenshot({ path: `node_modules/.cache/contas-receber/dashboard-${width}.png`, fullPage: true });
            assert.deepEqual(errors, []);
        } finally { await page.close(); }
    }
});
test("review estático: HTTP só no service, sem filtro/paginação local ou integrações Venda/PDV", async () => {
    const page = await readFile(new URL("../src/pages/Financeiro/ContasReceber.tsx", import.meta.url), "utf8");
    assert.doesNotMatch(page, /\.filter\(|\.sort\(|\.slice\(|listarClientes\(|listarContasFinanceiras\(|axios|vendaService|size:\s*(100|500)/);
    assert.match(page, /ordenacaoRemota/); assert.match(page, /setTotalItems\(r.totalItems\)/);
    const baixa = await readFile(new URL("../src/pages/Financeiro/ContaReceberBaixaDialog.tsx", import.meta.url), "utf8");
    assert.match(baixa, /useRemoteSearch/); assert.match(baixa, /size: 10/); assert.match(baixa, /crypto.randomUUID/);
});
test("drawer/histórico e baixa mobile mantêm scroll e nomes longos sem overflow", async () => {
    const { page } = await abrir({ descricao: "X".repeat(180), cliente: { ...cliente, nome: "Y".repeat(100) },
        recebimentos: [movimento(10, 40)] }, { width: 390, height: 840 });
    try {
        await detalhe(page); await page.waitForTimeout(350);
        const drawer = page.getByRole("dialog", { name: "Conta a receber #1", exact: true });
        assert.ok(await drawer.evaluate(el => el.scrollWidth <= el.clientWidth + 1));
        await page.screenshot({ path: "node_modules/.cache/contas-receber/historico-390.png" });
        await page.getByRole("button", { name: "Receber", exact: true }).click();
        const dialog = page.getByRole("dialog", { name: "Receber conta" }); await dialog.waitFor(); await page.waitForTimeout(350);
        assert.ok(await dialog.evaluate(el => el.scrollWidth <= el.clientWidth + 1));
        await page.screenshot({ path: "node_modules/.cache/contas-receber/baixa-390.png" });
    } finally { await page.close(); }
});

test("mobile usa linhas operacionais, filtros recolhíveis e paginação/ordenação remotas", async () => {
    const { page, estado } = await abrir({ valorRecebido: 40, saldo: 60, status: "PARCIAL" }, { width: 390, height: 844 });
    try {
        assert.equal(await page.getByRole("table").count(), 0);
        const linha = page.getByRole("article", { name: "Conta 1", exact: true });
        for (const texto of [cliente.nome, estado.conta.descricao, "Saldo a receber", "R$ 60,00", "Vencimento", "20/10/2026", "Valor original: R$ 100,00", "Recebido: R$ 40,00"])
            assert.ok(await linha.getByText(texto, { exact: true }).isVisible());
        for (const nome of ["Receber", "Consultar histórico"]) {
            const bounds = await linha.getByRole("button", { name: nome, exact: true }).boundingBox();
            assert.ok(bounds.height >= 44);
        }
        assert.equal(await page.getByRole("combobox", { name: "Status", exact: true }).isVisible(), true);
        assert.ok(await page.getByRole("textbox", { name: "Buscar descrição, cliente ou documento", exact: true }).isVisible());
        await page.getByRole("button", { name: "Próxima página" }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.page === "1");
        await page.getByRole("combobox", { name: "Ordenar por", exact: true }).click();
        await page.getByRole("option", { name: "Valor original", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.sort === "valorOriginal,asc");
        assert.equal(chamadas(estado, `${base}/pagina`).at(-1).params.page, "0");
        await page.getByRole("button", { name: "Ordem crescente", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.sort === "valorOriginal,desc");
        await page.getByRole("button", { name: /Mais filtros/ }).click();
        await page.getByRole("combobox", { name: "Status", exact: true }).click();
        await page.getByRole("option", { name: "Parcial", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.status === "PARCIAL");
        await page.getByRole("button", { name: "Limpar filtros" }).click();
        await esperar(() => !Object.hasOwn(chamadas(estado, `${base}/pagina`).at(-1).params, "status"));
        assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
    } finally { await page.close(); }
});

test("1440/1024/390 preservam dados, ações e estados financeiros sem overflow", async () => {
    await mkdir("node_modules/.cache/contas-receber", { recursive: true });
    const contas = [conta(1, { dataVencimento: "2020-01-01" }),
        conta(2, { descricao: "Serviço com recebimento parcial", status: "PARCIAL", valorRecebido: 40, saldo: 60 }),
        conta(3, { descricao: "Parcela de venda", origem: "VENDA_A_PRAZO", vendaId: 123 }),
        conta(4, { descricao: "Conta recebida", status: "RECEBIDA", valorRecebido: 100, saldo: 0 }),
        conta(5, { descricao: "Conta cancelada", status: "CANCELADA" })];
    for (const width of [1440, 1024, 390]) {
        const { page, errors } = await abrir({ dataVencimento: "2020-01-01" }, { width, height: 900 }, { contas });
        try {
            for (const label of ["Pendente · Vencida", "Parcial", "Recebida", "Cancelada"])
                assert.ok(await page.getByText(label, { exact: true }).isVisible());
            assert.equal(await page.getByRole("button", { name: "Receber", exact: true }).count(), 5);
            assert.equal(await page.getByRole("button", { name: "Receber", exact: true }).nth(3).isDisabled(), true);
            assert.equal(await page.getByRole("button", { name: "Receber", exact: true }).nth(4).isDisabled(), true);
            if (width >= 600) {
                const tabela = page.getByRole("table");
                const cartoes = page.getByRole("list", { name: "Resultados em cartões" });
                assert.equal((await tabela.count()) + (await cartoes.count()), 1);
                if (await tabela.count()) {
                    assert.ok(await page.getByRole("columnheader", { name: "Saldo a receber", exact: true }).isVisible());
                    assert.ok(await page.getByRole("columnheader", { name: "Status", exact: true }).isVisible());
                    assert.ok(await page.locator(".MuiTableContainer-root").evaluate(el => getComputedStyle(el).overflowX === "auto"));
                    assert.ok(await page.getByText("Pendente · Vencida", { exact: true }).evaluate(el => {
                        const chip = el.closest(".MuiChip-root").getBoundingClientRect();
                        const cell = el.closest("td").getBoundingClientRect(); return chip.right <= cell.right - 4;
                    }));
                } else {
                    for (const label of ["Saldo a receber", "Status", "Vencimento"]) assert.ok(await cartoes.getByText(label, { exact: true }).first().isVisible());
                    assert.ok(await page.getByText("Pendente · Vencida", { exact: true }).evaluate(el => Boolean(el.closest('[role="listitem"]'))));
                }
            }
            assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
            await page.screenshot({ path: `node_modules/.cache/contas-receber/listagem-${width}.png`, fullPage: true });
            await page.getByRole("button", { name: "Consultar histórico", exact: true }).first().click();
            const drawer = page.getByRole("dialog", { name: "Conta a receber #1", exact: true });
            await drawer.getByText("Histórico de recebimentos", { exact: true }).waitFor();
            assert.ok(await drawer.getByRole("definition").filter({ hasText: "R$ 100,00" }).count() >= 1);
            const bounds = await drawer.boundingBox(); assert.equal(Math.round(bounds.width), width < 600 ? width : 760);
            await page.waitForTimeout(350);
            await page.screenshot({ path: `node_modules/.cache/contas-receber/detalhe-${width}.png` });
            assert.deepEqual(errors, []);
        } finally { await page.close(); }
    }
});

test("atualizar preserva filtros e resumo enquanto apenas a listagem está carregando", async () => {
    const { page, estado } = await abrir({}, { width: 390, height: 844 });
    try {
        await page.getByRole("button", { name: /Mais filtros/ }).click();
        await page.getByRole("combobox", { name: "Status", exact: true }).click();
        await page.getByRole("option", { name: "Pendente", exact: true }).click();
        await esperar(() => chamadas(estado, `${base}/pagina`).at(-1).params.status === "PENDENTE");
        estado.atrasoListagem = 900;
        await page.getByRole("button", { name: "Atualizar contas", exact: true }).click();
        await page.getByText("Carregando dados…", { exact: true }).waitFor();
        assert.equal(await page.getByRole("button", { name: "Atualizar contas", exact: true }).getAttribute("aria-busy"), "true");
        assert.ok(await page.getByRole("region", { name: "Resumo financeiro de contas a receber" }).getByText("R$ 330,00", { exact: true }).isVisible());
        await page.screenshot({ path: "node_modules/.cache/contas-receber/loading-390.png", fullPage: true });
        await page.getByText("Carregando dados…", { exact: true }).waitFor({ state: "hidden" });
        assert.equal(chamadas(estado, `${base}/pagina`).at(-1).params.status, "PENDENTE");
        assert.equal(await page.getByRole("button", { name: "Atualizar contas", exact: true }).getAttribute("aria-busy"), "false");
    } finally { await page.close(); }
});

test("baixa prioriza saldo e valor recebido, identifica parcial e preserva histórico individual", async () => {
    for (const width of [1440, 390]) {
        const { page, estado } = await abrir({ valorRecebido: 40, saldo: 60, status: "PARCIAL", recebimentos: [movimento(10, 20), movimento(11, 20)] }, { width, height: 900 });
        try {
            await detalhe(page);
            for (const id of [10, 11]) {
                const baixa = page.getByRole("region", { name: `Recebimento ${id}`, exact: true });
                assert.ok(await baixa.getByText("Valor desta baixa", { exact: true }).isVisible());
                assert.ok(await baixa.getByText("Conta destino: Banco principal", { exact: true }).isVisible());
                assert.ok(await baixa.getByRole("button", { name: "Estornar recebimento de R$ 20,00", exact: true }).isVisible());
            }
            await page.waitForTimeout(350);
            await page.screenshot({ path: `node_modules/.cache/contas-receber/recebimentos-${width}.png` });
            await page.getByRole("button", { name: "Receber", exact: true }).click();
            const dialog = page.getByRole("dialog", { name: "Receber conta" });
            await dialog.waitFor();
            await page.waitForTimeout(350);
            await page.screenshot({ path: `node_modules/.cache/contas-receber/receber-${width}.png` });
            const valor = dialog.getByRole("textbox", { name: "Valor recebido agora (R$)", exact: true });
            const destino = dialog.getByRole("combobox", { name: "Conta de destino", exact: true });
            assert.ok((await valor.boundingBox()).y < (await destino.boundingBox()).y);
            const saldo = dialog.getByText("Saldo a receber: R$ 60,00", { exact: true });
            assert.equal(await saldo.evaluate(el => getComputedStyle(el).fontSize), "24px");
            await valor.fill("20"); await dialog.getByText("Recebimento parcial", { exact: true }).waitFor();
            assert.equal(chamadas(estado, `${base}/1/receber`).length, 0);
            await escolherDestino(page); await page.waitForTimeout(350);
            await page.screenshot({ path: `node_modules/.cache/contas-receber/receber-${width}.png` });
            assert.ok(await dialog.evaluate(el => el.scrollWidth <= el.clientWidth + 1));
        } finally { await page.close(); }
    }
});


test("padronizacao cb80060: grid completo, ações e documento do cliente", async () => {
    const {page,estado,errors}=await abrir({}, {width:1366,height:900}, {filtrosRecolhidos:true});
    try {
        const tabela = page.getByRole("table");
        if (await tabela.count()) assert.deepEqual(await page.getByRole("columnheader").allTextContents(), ["Cliente","Documento do cliente","Descrição","Vencimento","Status","Saldo a receber","Valor original","Recebido","Ações"]);
        else {
            const cartoes = page.getByRole("list", { name: "Resultados em cartões" });
            for (const label of ["Cliente","Documento do cliente","Descrição","Vencimento","Status","Saldo a receber","Valor original","Recebido","Ações"])
                assert.ok(await cartoes.getByText(label, { exact: true }).first().isVisible());
        }
        assert.ok(await page.getByRole("combobox",{name:"Status",exact:true}).isVisible());
        assert.equal(await page.getByRole("combobox",{name:"Cliente",exact:true}).isVisible(),false);
        await page.getByRole("button",{name:"Mais ações da conta #1",exact:true}).click();
        await page.getByRole("menuitem",{name:"Cancelar conta",exact:true}).click();
        const confirmacao=page.getByRole("dialog",{name:"Cancelar conta?"});
        await confirmacao.waitFor();
        assert.equal(chamadas(estado,`${base}/1/cancelar`).length,0);
        await confirmacao.getByRole("button",{name:"Voltar",exact:true}).click();
        await page.getByRole("button",{name:"Fechar detalhe",exact:true}).click();
        await page.getByRole("button",{name:"Editar conta",exact:true}).click();
        await page.getByRole("dialog",{name:"Editar conta a receber"}).waitFor();
        assert.deepEqual(errors,[]);
    } finally {await page.close();}
});

test("padronizacao cb80060: edição verifica histórico completo sem alterar bloqueio existente",async()=>{
    const {page,estado}=await abrir({recebimentos:[movimento(10,100,{estornada:true})]});
    try {
        await page.getByRole("button",{name:"Editar conta",exact:true}).click();
        await page.getByText("Histórico de recebimentos",{exact:true}).waitFor();
        assert.equal(await page.getByRole("dialog",{name:"Editar conta a receber"}).count(),0);
        assert.equal(estado.requests.filter(r=>r.method==='PUT').length,0);
    }finally{await page.close();}
});

test("padronizacao cb80060: indicadores distinguem loading, erro e zero e retry é independente",async()=>{
    const {page,estado}=await abrir({},undefined,{filtrosRecolhidos:true,atrasoResumo:1300,falhaResumo:false});
    try {
        const regiao=page.getByRole('region',{name:'Resumo financeiro de contas a receber'});
        assert.equal(await regiao.getByLabel('Consultando indicador').count(),5);
        await regiao.getByText('R$ 330,00',{exact:true}).waitFor();
        const antes=chamadas(estado,`${base}/pagina`).length;estado.falhaResumo=true;
        await page.getByRole('button',{name:'Atualizar contas',exact:true}).click();
        await regiao.getByText('Indisponível',{exact:true}).first().waitFor();
        assert.equal(await regiao.getByText('Indisponível',{exact:true}).count(),5);
        await esperar(()=>chamadas(estado,`${base}/pagina`).length>antes);
        const paginas=chamadas(estado,`${base}/pagina`).length;
        estado.falhaResumo=false;estado.resumo=Object.fromEntries(Object.keys(resumo).map(k=>[k,{total:0,quantidade:0}]));
        await regiao.getByRole('button',{name:'Tentar novamente',exact:true}).click();await regiao.getByText('Sem movimento',{exact:true}).first().waitFor();
        assert.equal(await regiao.getByText('Sem movimento',{exact:true}).count(),5);
        assert.equal(chamadas(estado,`${base}/pagina`).length,paginas);
    }finally{await page.close();}
});
