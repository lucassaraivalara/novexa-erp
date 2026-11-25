import type { PaginaResponse } from "../types/paginacao";
import type { ConfirmarDevolucao, Devolucao, DevolucaoResumo, ElegibilidadeDevolucao } from "../types/devolucao";
import api from "./api";

export type FiltrosDevolucao = {
    vendaId?: number;
    dataInicial?: string;
    dataFinal?: string;
};

export async function listarDevolucoes(filtros: FiltrosDevolucao, page: number, size: number,
    sort: string, signal?: AbortSignal): Promise<PaginaResponse<DevolucaoResumo>> {
    return (await api.get<PaginaResponse<DevolucaoResumo>>("/devolucoes", {
        params: { ...filtros, page, size, sort }, signal,
    })).data;
}

export async function buscarDevolucao(id: number, signal?: AbortSignal): Promise<Devolucao> {
    return (await api.get<Devolucao>(`/devolucoes/${id}`, { signal })).data;
}

export async function buscarElegibilidadeDevolucao(vendaId: number, signal?: AbortSignal): Promise<ElegibilidadeDevolucao> {
    return (await api.get<ElegibilidadeDevolucao>(`/devolucoes/vendas/${vendaId}/elegibilidade`, { signal })).data;
}

export async function confirmarDevolucao(pedido: ConfirmarDevolucao, chaveIdempotencia: string): Promise<Devolucao> {
    return (await api.post<Devolucao>("/devolucoes", pedido, {
        headers: { "Idempotency-Key": chaveIdempotencia },
    })).data;
}

export async function confirmarReembolsoExterno(reembolsoId: number, evidencia: string): Promise<Devolucao> {
    return (await api.post<Devolucao>(`/devolucoes/reembolsos-externos/${reembolsoId}/confirmacao`, { evidencia })).data;
}
