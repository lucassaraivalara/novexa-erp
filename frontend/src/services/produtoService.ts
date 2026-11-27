import axios from "axios";
import type { Produto, ProdutoInput } from "../types/produto";
import api from "./api";
import type { PaginaResponse } from "../types/paginacao";

export type FiltrosProduto = {
    busca?: string; campoBusca?: string; situacao?: string; situacaoEstoque?: string;
    categoriaId?: number; subcategoriaId?: number; marcaId?: number;
    page?: number; size?: number; sort?: string;
};
export async function listarProdutosPaginado(params: FiltrosProduto, signal?: AbortSignal) {
    return (await api.get<PaginaResponse<Produto>>("/produtos", { params, signal })).data;
}

export async function pesquisarProdutos(
    termo: string,
    signal?: AbortSignal,
): Promise<Produto[]> {
    if (!termo.trim()) return [];
    const resposta = await api.get<Produto[]>("/produtos/buscar", {
        params: { termo },
        signal,
    });

    return resposta.data;
}

export async function buscarProdutoPorId(
    id: number,
): Promise<Produto> {
    const resposta = await api.get<Produto>(`/produtos/${id}`);

    return resposta.data;
}

export async function cadastrarProduto(dados: ProdutoInput): Promise<Produto> {
    const resposta = await api.post<Produto>("/produtos", dadosSemSaldo(dados));
    return resposta.data;
}

export async function atualizarProduto(
    id: number,
    dados: ProdutoInput,
): Promise<Produto> {
    const resposta = await api.put<Produto>(`/produtos/${id}`, dadosSemSaldo(dados));
    return resposta.data;
}

export async function enviarImagemProduto(id: number, arquivo: File): Promise<Produto> {
    const formulario = new FormData();
    const imagemWebp = arquivo.type === "image/webp" ? arquivo : await converterParaWebp(arquivo);
    const nomeWebp = `${arquivo.name.replace(/\.[^.]+$/, "") || "produto"}.webp`;
    formulario.append("arquivo", imagemWebp, nomeWebp);
    const resposta = await api.post<Produto>(`/produtos/${id}/imagem`, formulario);
    return resposta.data;
}

async function converterParaWebp(arquivo: File): Promise<Blob> {
    let imagem: ImageBitmap;
    try {
        imagem = await createImageBitmap(arquivo);
    } catch {
        throw new Error("Não foi possível abrir a imagem selecionada para conversão WebP.");
    }
    try {
        const canvas = document.createElement("canvas");
        canvas.width = imagem.width;
        canvas.height = imagem.height;
        const contexto = canvas.getContext("2d");
        if (!contexto) throw new Error("Seu navegador não consegue converter esta imagem para WebP.");
        contexto.drawImage(imagem, 0, 0);
        const resultado = await new Promise<Blob>((resolve, reject) => canvas.toBlob(
            blob => blob ? resolve(blob) : reject(new Error("Seu navegador não conseguiu converter esta imagem para WebP.")),
            "image/webp", 0.84,
        ));
        if (resultado.type !== "image/webp") {
            throw new Error("Seu navegador não oferece conversão para WebP. Atualize o navegador e tente novamente.");
        }
        return resultado;
    } finally {
        imagem.close();
    }
}

export async function removerImagemProduto(id: number): Promise<Produto> {
    const resposta = await api.delete<Produto>(`/produtos/${id}/imagem`);
    return resposta.data;
}

function dadosSemSaldo(dados: ProdutoInput): ProdutoInput {
    const dadosProduto = { ...dados } as ProdutoInput & { estoqueAtual?: number };
    delete dadosProduto.estoqueAtual;
    return dadosProduto;
}

export async function excluirProduto(id: number): Promise<void> {
    await api.delete(`/produtos/${id}`);
}

export type KitDependente = {
    id: number;
    nome: string;
};

export async function listarKitsDependentes(id: number, signal?: AbortSignal): Promise<KitDependente[]> {
    const resposta = await api.get<KitDependente[]>(`/produtos/${id}/kits-dependentes`, { signal });
    return resposta.data;
}

export function obterMensagemDaApi(
    erro: unknown,
    mensagemPadrao: string,
): string {
    if (!axios.isAxiosError(erro)) {
        return mensagemPadrao;
    }

    if (typeof erro.response?.data === "string" && erro.response.data.trim()) {
        return erro.response.data;
    }

    if (erro.response?.data && typeof erro.response.data === "object") {
        const dados = erro.response.data as { message?: unknown; detail?: unknown };
        const mensagem = typeof dados.message === "string"
            ? dados.message
            : typeof dados.detail === "string"
                ? dados.detail
                : null;

        if (mensagem?.trim()) {
            return mensagem;
        }
    }

    if (erro.code === "ECONNABORTED" || erro.code === "ETIMEDOUT") {
        return "A comunicação com o backend expirou. Tente novamente.";
    }

    if (!erro.response) {
        return "O navegador não recebeu resposta do backend. Verifique a conexão, o CORS e o proxy da API.";
    }

    return `O backend respondeu com HTTP ${erro.response.status}. ${mensagemPadrao}`;
}
