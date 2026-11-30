import axios from "axios";
import api from "./api";
import type { PaginaResponse } from "../types/paginacao";
import type { ClassificacaoOnline, LojaVirtual, ProdutoLojaVirtual, ResumoProdutosLojaVirtual, ResultadoPublicacaoLoja } from "../types/lojaVirtual";

export type FiltrosLojaVirtual = {
    page: number;
    size: number;
    sort?: string;
    ativo?: boolean;
};

export type LojaVirtualInput = {
    nome: string;
};

export const listarLojasVirtuais = async (params: FiltrosLojaVirtual, signal?: AbortSignal) =>
    (await api.get<PaginaResponse<LojaVirtual>>("/lojas-virtuais", { params, signal })).data;

export const consultarLojaVirtual = async (id: number, signal?: AbortSignal) =>
    (await api.get<LojaVirtual>(`/lojas-virtuais/${id}`, { signal })).data;

export const criarLojaVirtual = async (dados: LojaVirtualInput) =>
    (await api.post<LojaVirtual>("/lojas-virtuais", { ...dados, tipoIntegracao: "SITE_LOJA" })).data;

export const atualizarLojaVirtual = async (id: number, dados: LojaVirtualInput) =>
    (await api.put<LojaVirtual>(`/lojas-virtuais/${id}`, dados)).data;

export const alterarSituacaoLojaVirtual = async (id: number, ativo: boolean) =>
    (await api.patch<LojaVirtual>(`/lojas-virtuais/${id}/situacao`, { ativo })).data;

export const listarProdutosLojaVirtual = async (lojaId: number,
    params: { page: number; size: number; busca: string; sort: string; situacao?: "TODOS" | "PUBLICADOS" | "DISPONIVEIS" | "PENDENTES" }, signal?: AbortSignal) =>
    (await api.get<PaginaResponse<ProdutoLojaVirtual>>(`/lojas-virtuais/${lojaId}/produtos`, { params, signal })).data;

export const consultarResumoProdutosLojaVirtual = async (lojaId: number, signal?: AbortSignal) =>
    (await api.get<ResumoProdutosLojaVirtual>(`/lojas-virtuais/${lojaId}/produtos/resumo`, { signal })).data;

export const alterarPublicacaoLojaVirtual = async (lojaId: number, produtoId: number, publicado: boolean,
    confirmarAvisos = false) =>
    (await api.put<ResultadoPublicacaoLoja>(`/lojas-virtuais/${lojaId}/produtos/${produtoId}/publicacao`, {
        publicado, ...(confirmarAvisos ? { confirmarAvisos: true } : {}),
    })).data;

export const alterarPublicacoesLojaVirtual = async (lojaId: number, produtoIds: number[], publicado: boolean,
    confirmarAvisos = false) =>
    (await api.put<ResultadoPublicacaoLoja[]>(`/lojas-virtuais/${lojaId}/produtos/publicacoes`, {
        produtoIds, publicado, ...(confirmarAvisos ? { confirmarAvisos: true } : {}),
    })).data;

export const revisarClassificacaoOnlineLojaVirtual = async (lojaId: number, produtoId: number,
    pedido: { classificacao: "PERMITIDO" | "RESTRITO"; justificativa: string }) =>
    (await api.put<ClassificacaoOnline>(`/lojas-virtuais/${lojaId}/produtos/${produtoId}/classificacao-online`, pedido)).data;

export function mensagemLojaVirtual(erro: unknown, padrao: string): string {
    if (!axios.isAxiosError(erro)) return padrao;
    if (!erro.response) return "Não foi possível comunicar com o servidor. Tente novamente.";
    return typeof erro.response.data === "string"
        ? erro.response.data
        : erro.response.data?.detail ?? erro.response.data?.message ?? padrao;
}
