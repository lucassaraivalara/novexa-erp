import type { Produto } from "../../types/produto";

export type SituacaoEstoque = "SEM CONTROLE" | "NEGATIVO" | "ZERADO" | "BAIXO" | "NORMAL";

const formatoQuantidade = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 3 });

export function quantidadeComUnidade(valor: number | null, unidade?: string | null): string {
    return `${valor == null ? "—" : formatoQuantidade.format(valor)} ${unidade?.trim() || "(unidade não informada)"}`;
}

export function saldoFisicoOperacional(produto: Pick<Produto, "composto" | "estoqueAtual" | "saldoFisico">): number {
    return produto.composto ? (produto.saldoFisico ?? 0) : produto.estoqueAtual;
}

export function impedimentoMovimentacao(
    produto: Pick<Produto, "ativo" | "composto" | "controlaEstoque" | "saldoFisico">,
    operacao?: "ENTRADA" | "SAIDA" | "AJUSTE",
): string {
    if (produto.composto) {
        if (produto.ativo === false) return "Produto inativo. Reative o cadastro para movimentar.";
        const residual = produto.saldoFisico ?? 0;
        if (operacao === "SAIDA" && residual > 0) return "";
        if (operacao === "AJUSTE" && residual !== 0) return "";
        return "Kit/Combo não recebe estoque físico. Movimente os componentes.";
    }
    if (!produto.ativo) return "Produto inativo. Reative o cadastro para movimentar.";
    if (!produto.controlaEstoque) return "Produto sem controle de estoque. Revise o cadastro para movimentar.";
    return "";
}

export function situacaoEstoque(produto: Pick<Produto, "controlaEstoque" | "estoqueAtual" | "estoqueMinimo">): SituacaoEstoque {
    if (!produto.controlaEstoque) return "SEM CONTROLE";
    if (produto.estoqueAtual < 0) return "NEGATIVO";
    if (produto.estoqueAtual <= 0) return "ZERADO";
    if (produto.estoqueAtual <= produto.estoqueMinimo) return "BAIXO";
    return "NORMAL";
}

export function novoSaldoEsperado(tipo: "ENTRADA" | "SAIDA" | "AJUSTE", saldoAtual: number, valor: number): number {
    if (tipo === "ENTRADA") return saldoAtual + valor;
    if (tipo === "SAIDA") return saldoAtual - valor;
    return valor;
}
