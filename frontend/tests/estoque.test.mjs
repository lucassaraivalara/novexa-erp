import { test, beforeEach } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";
import { readFile } from "node:fs/promises";

const server = await createServer({ server: { middlewareMode: true }, appType: "custom" });
const { situacaoEstoque, novoSaldoEsperado, quantidadeComUnidade, impedimentoMovimentacao } = await server.ssrLoadModule("/src/pages/Estoque/estoqueRegras.ts");
const { listarProdutosEstoque, registrarEntrada, registrarSaida, registrarAjuste, listarHistoricoProduto, obterMensagemEstoque } = await server.ssrLoadModule("/src/services/estoqueService.ts");
const apiModule = await server.ssrLoadModule("/src/services/api.ts");
const { AxiosError } = await server.ssrLoadModule("axios");
await server.close();

beforeEach(() => {
    globalThis.localStorage = {
        getItem: () => null,
        setItem: () => {},
        removeItem: () => {},
    };
    apiModule.default.defaults.adapter = async (config) => ({
        config,
        status: 200,
        statusText: "OK",
        headers: {},
        data: config.url === "/produtos" ? [] : [],
    });
});

test("classifica estoque normal, baixo, zerado, negativo e sem controle", () => {
    assert.equal(situacaoEstoque({ controlaEstoque: true, estoqueAtual: 11, estoqueMinimo: 10 }), "NORMAL");
    assert.equal(situacaoEstoque({ controlaEstoque: true, estoqueAtual: 10, estoqueMinimo: 10 }), "BAIXO");
    assert.equal(situacaoEstoque({ controlaEstoque: true, estoqueAtual: 0, estoqueMinimo: 10 }), "ZERADO");
    assert.equal(situacaoEstoque({ controlaEstoque: true, estoqueAtual: -3, estoqueMinimo: 10 }), "NEGATIVO");
    assert.equal(situacaoEstoque({ controlaEstoque: false, estoqueAtual: -3, estoqueMinimo: 10 }), "SEM CONTROLE");
});

test("calcula entrada, saída e ajuste como novo saldo", () => {
    assert.equal(novoSaldoEsperado("ENTRADA", 10, 5), 15);
    assert.equal(novoSaldoEsperado("SAIDA", 10, 3), 7);
    assert.equal(novoSaldoEsperado("AJUSTE", 15, 12), 12);
});

test("quantidade mantém unidade, frações e saldo negativo sem presumir UN", () => {
    assert.equal(quantidadeComUnidade(1.25, "KG"), "1,25 KG");
    assert.equal(quantidadeComUnidade(-2.125, "UN"), "-2,125 UN");
    assert.equal(quantidadeComUnidade(0, ""), "0 (unidade não informada)");
    assert.equal(impedimentoMovimentacao({ ativo: true, controlaEstoque: true }), "");
    assert.match(impedimentoMovimentacao({ composto: true }), /componentes/);
    assert.equal(impedimentoMovimentacao({ ativo: true, composto: true, controlaEstoque: true, saldoFisico: 4 }, "SAIDA"), "");
    assert.equal(impedimentoMovimentacao({ ativo: true, composto: true, controlaEstoque: true, saldoFisico: 4 }, "AJUSTE"), "");
    assert.match(impedimentoMovimentacao({ ativo: true, composto: true, controlaEstoque: true, saldoFisico: 4 }, "ENTRADA"), /componentes/);
    assert.match(impedimentoMovimentacao({ ativo: false }), /Reative/);
    assert.match(impedimentoMovimentacao({ ativo: true, controlaEstoque: false }), /sem controle/);
});

test("mensagem estruturada preserva causa funcional e oculta erro interno", () => {
    const erro = (status, data) => new AxiosError("Falha", "ERR_BAD_RESPONSE", undefined, undefined, { status, data });
    assert.equal(obterMensagemEstoque(erro(409, { detail: "Saldo insuficiente." }), "Falha"), "Saldo insuficiente.");
    assert.equal(obterMensagemEstoque(erro(400, { message: "Período inválido." }), "Falha"), "Período inválido.");
    assert.doesNotMatch(obterMensagemEstoque(erro(500, "SQL stack trace"), "Falha"), /SQL|stack/);
    assert.match(obterMensagemEstoque(new AxiosError("Network"), "Falha"), /consulte o saldo e o histórico/);
});

test("serviço usa endpoints oficiais sem enviar empresa ou usuário", async () => {
    const chamadas = [];
    apiModule.default.defaults.adapter = async (config) => {
        chamadas.push({ url: config.url, method: config.method, data: config.data, params: config.params });
        return { config, status: 200, statusText: "OK", headers: {}, data: [] };
    };

    await listarProdutosEstoque();
    await registrarEntrada({ produtoId: 4, quantidade: 5, motivo: "Compra" });
    await registrarSaida({ produtoId: 4, quantidade: 2 });
    await registrarAjuste({ produtoId: 4, quantidade: 12 });
    await listarHistoricoProduto(4);

    assert.deepEqual(chamadas.map((chamada) => [chamada.method, chamada.url]), [
        ["get", "/produtos"],
        ["post", "/estoque/movimentacoes/entrada"],
        ["post", "/estoque/movimentacoes/saida"],
        ["post", "/estoque/movimentacoes/ajuste"],
        ["get", "/estoque/movimentacoes/produto/4"],
    ]);
    for (const chamada of chamadas) {
        assert.equal(chamada.params?.empresaId, undefined);
        assert.equal(chamada.params?.usuarioId, undefined);
        if (chamada.data) {
            assert.equal(chamada.data.includes("empresaId"), false);
            assert.equal(chamada.data.includes("usuarioId"), false);
        }
    }
});

test("nova consulta de produtos retorna o saldo atualizado pela API", async () => {
    let consulta = 0;
    apiModule.default.defaults.adapter = async (config) => {
        consulta += 1;
        return {
            config, status: 200, statusText: "OK", headers: {},
            data: { items: [{ id: 4, nome: "Produto", estoqueAtual: consulta === 1 ? 5 : 10 }], totalItems: 1 },
        };
    };

    assert.equal((await listarProdutosEstoque()).items[0].estoqueAtual, 5);
    assert.equal((await listarProdutosEstoque()).items[0].estoqueAtual, 10);
    assert.equal(consulta, 2);
});

test("histórico preserva saldo, quantidade, motivo, usuário e data retornados pela API", async () => {
    const movimento = {
        id: 8, produtoId: 4, produtoNome: "Produto", tipo: "ENTRADA", origem: "MANUAL",
        quantidade: 5, saldoAnterior: 5, saldoPosterior: 10, motivo: "Compra",
        dataHora: "2026-09-14T10:00:00Z", usuarioId: 2, nomeUsuario: "Operador",
    };
    apiModule.default.defaults.adapter = async (config) => ({
        config, status: 200, statusText: "OK", headers: {}, data: { items: [movimento], totalItems: 1 },
    });

    assert.deepEqual((await listarHistoricoProduto(4)).items, [movimento]);
});

test("erro de estoque insuficiente preserva a mensagem de negócio", () => {
    const erro = new AxiosError("Falha", "ERR_BAD_RESPONSE", undefined, undefined, {
        status: 409, statusText: "Conflict", headers: {}, data: "Estoque insuficiente: Produto.",
    });

    assert.equal(obterMensagemEstoque(erro, "Falha na movimentação."), "Estoque insuficiente: Produto.");
});

test("tela de estoque preserva busca, ações e diálogos acessíveis", async () => {
    const fonte = await readFile(new URL("../src/pages/Estoque/Estoque.tsx", import.meta.url), "utf8");

    assert.match(fonte, /campoBuscaAtivo=\{campoBusca === null/);
    assert.match(fonte, /buscaPorColuna=\{\{ campo: campoBusca, onSelecionar: selecionarCampoBusca \}\}/);
    assert.match(fonte, /"Pesquisar por produto ou código…"/);
    assert.match(fonte, /nome: \{ rotulo: "Produto", placeholder: "Pesquisar por produto…" \}/);
    assert.match(fonte, /codigoEstoque: \{ rotulo: "Código", placeholder: "Pesquisar por código…" \}/);
    assert.equal((fonte.match(/pesquisavel: true/g) ?? []).length, 2);
    assert.match(fonte, /tooltip: "Registrar entrada avulsa"/);
    assert.match(fonte, /tooltip: "Registrar saída"/);
    assert.match(fonte, /tooltip: "Ajustar novo saldo físico"/);
    assert.match(fonte, /tooltip: "Consultar histórico"/);
    assert.match(fonte, /aria-labelledby="estoque-movimentacao-titulo"/);
    assert.match(fonte, /aria-labelledby="estoque-historico-titulo"/);
    assert.match(fonte, /name="quantidade"/);
    assert.match(fonte, /<CampoQuantidade canonico/);
    const campo = await readFile(new URL("../src/components/ui/CampoDecimal.tsx", import.meta.url), "utf8");
    assert.match(campo, /inputMode: casas === 0 \? "numeric" : "decimal"/);
    assert.match(fonte, /e\.key === "Enter"/);
    assert.match(fonte, /Registrando…/);
});
