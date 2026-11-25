import api from "./api";
import axios from "axios";
import type { PaginaResponse } from "../types/paginacao";
import type { ContaReceber } from "../types/contaReceber";

export type FormaPagamento = "DINHEIRO" | "PIX" | "CARTAO_DEBITO" | "CARTAO_CREDITO";
export type PagamentoVenda = {
    id: number; vendaId: number; formaPagamento: FormaPagamento; valor: number;
    status: "REGISTRADO" | "CANCELADO"; configuracaoNomeExibicao: string | null;
    configuracaoTipo: string | null; configuracaoContaFinanceiraDestinoNome: string | null;
    modoRecebimentoSnapshot?: "CONTROLADO" | "SIMPLIFICADO" | null;
    parcelasConsumidor?: number | null;
    confirmadoFinanceiramente: boolean; dataConfirmacaoFinanceira: string | null;
    usuarioConfirmacaoFinanceiraId: number | null; movimentacaoFinanceiraId: number | null;
};
export type StatusVenda = "ABERTA" | "FATURADA" | "CANCELADA";
export type PagamentoVendaInput = {
    configuracaoFormaPagamentoId: number;
    valor: number;
    valorRecebido?: number;
    parcelasConsumidor?: number;
};
export type ParcelaPrazoVendaInput = { valor: number; vencimento: string };
export type VendaInput = {
    confirmarEstoqueInsuficiente?: boolean;
    chaveRequisicao: string;
    itens: { produtoId: number; quantidade: number; precoUnitarioEsperado: number }[];
    clienteId: number | null; desconto: number; taxaEntrega?: number; totalEsperado: number; formaPagamento?: FormaPagamento;
    valorRecebido?: number; entrega: string; observacoes: string;
    pagamentos?: PagamentoVendaInput[];
    parcelasPrazo?: ParcelaPrazoVendaInput[];
    creditoCliente?: number;
    formaPagamentoId?: number;
    sessaoCaixaId?: number;
    configuracaoFormaPagamentoId?: number;
};
export type Venda = { id: number; total: number; troco: number; dataHora: string };
export type VendaResumo = {
    id: number;
    dataHora: string;
    clienteId: number | null;
    nomeCliente: string | null;
    total: number;
    status: StatusVenda;
    sessaoCaixaId: number | null;
};
export type ItemVenda = {
    componentesConsumidos?: { produtoId: number; nome: string; unidade: string; quantidade: number; custoUnitario: number; composicaoId: number; movimentoId: number; reversaoId: number | null }[];
    id: number;
    produtoId: number;
    nomeProduto: string;
    quantidade: number;
    precoUnitario: number;
    subtotal: number;
    movimentacaoEstoqueId: number | null;
    ordem: number;
};
export type VendaDetalhe = {
    id: number;
    dataHora: string;
    subtotal: number;
    desconto: number;
    taxaEntrega?: number;
    total: number;
    formaPagamento: FormaPagamento | null;
    valorRecebido: number | null;
    troco: number | null;
    clienteId: number | null;
    entrega: string | null;
    observacoes: string | null;
    itens: ItemVenda[];
    status: StatusVenda;
    sessaoCaixaId: number | null;
    usuarioNome?: string | null;
    contasReceber?: ContaReceber[];
    valorPrazo?: number;
};
export type FiltrosVenda = {
    referenciaData?: "FATURAMENTO";
    status?: StatusVenda;
    dataInicial?: string;
    dataFinal?: string;
    clienteId?: number;
};

export async function finalizarVenda(pedido: VendaInput): Promise<Venda> {
    return (await api.post<Venda>("/vendas", pedido, { timeout: 15000 })).data;
}

export async function listarVendasSessao(sessaoId: number, signal?: AbortSignal): Promise<VendaDetalhe[]> {
    return (await api.get<VendaDetalhe[]>(`/vendas/por-sessao/${sessaoId}`, { signal })).data;
}

export async function listarVendasPaginado(filtros: FiltrosVenda, page: number, size: number, sort: string, signal?: AbortSignal): Promise<PaginaResponse<VendaResumo>> {
    const params = { ...filtros, page, size, sort };
    return (await api.get<PaginaResponse<VendaResumo>>("/vendas", { params, signal })).data;
}

export async function buscarVenda(id: number, signal?: AbortSignal): Promise<VendaDetalhe> {
    return (await api.get<VendaDetalhe>(`/vendas/${id}`, { signal })).data;
}

export async function cancelarVenda(id: number): Promise<VendaDetalhe> {
    return (await api.post<VendaDetalhe>(`/vendas/${id}/cancelar`)).data;
}

export async function listarPagamentosVenda(vendaId: number, signal?: AbortSignal): Promise<PagamentoVenda[]> {
    return (await api.get<PagamentoVenda[]>(`/vendas/${vendaId}/pagamentos`, { signal })).data;
}

export async function confirmarRecebimentoPix(pagamentoId: number): Promise<PagamentoVenda> {
    return (await api.post<PagamentoVenda>(`/financeiro/pagamentos/${pagamentoId}/confirmar-recebimento`)).data;
}

export function mensagemConfirmacaoPix(erro: unknown): string {
    if (axios.isAxiosError(erro) && erro.response?.status === 403)
        return "Acesso não permitido para confirmar recebimento PIX.";
    return mensagemVenda(erro, "Não foi possível confirmar o recebimento PIX.");
}

function mensagemResposta(data: unknown): string | null {
    if (typeof data === "string") return data.trim() || null;
    if (!data || typeof data !== "object") return null;

    const resposta = data as Record<string, unknown>;
    for (const campo of ["detail", "message"]) {
        const valor = resposta[campo];
        if (typeof valor === "string" && valor.trim()) return valor.trim();
    }
    return null;
}

export function mensagemVenda(erro: unknown, padrao: string): string {
    if (!axios.isAxiosError(erro)) return padrao;
    if (!erro.response) return "Não foi possível comunicar com o servidor. Tente novamente.";
    return mensagemResposta(erro.response.data) ?? padrao;
}
