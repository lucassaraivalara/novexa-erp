import type { PaginaResponse } from "../types/paginacao";
import type { CreditoClienteEvento, CreditoClienteSaldo } from "../types/devolucao";
import api from "./api";

export async function buscarSaldoCredito(clienteId: number, signal?: AbortSignal): Promise<CreditoClienteSaldo> {
    return (await api.get<CreditoClienteSaldo>("/creditos-clientes/saldo", {
        params: { clienteId }, signal,
    })).data;
}

export async function listarHistoricoCredito(clienteId: number, page: number, size: number,
    signal?: AbortSignal): Promise<PaginaResponse<CreditoClienteEvento>> {
    return (await api.get<PaginaResponse<CreditoClienteEvento>>("/creditos-clientes/historico", {
        params: { clienteId, page, size }, signal,
    })).data;
}
