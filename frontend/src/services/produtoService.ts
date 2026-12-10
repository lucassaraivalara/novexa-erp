import axios from "axios";
import type { ContextoConversaoKit, Produto, ProdutoInput } from "../types/produto";
import api from "./api";
import type { PaginaResponse } from "../types/paginacao";
import { obterSessao } from "../utils/auth/sessao";

export type FiltrosProduto = {
    busca?: string; campoBusca?: string; situacao?: string; situacaoEstoque?: string;
    categoriaId?: number; subcategoriaId?: number; marcaId?: number;
    page?: number; size?: number; sort?: string;
};

export type TipoFiltroHistoricoPreco = "TODOS" | "CUSTO" | "VENDA";

export type HistoricoPrecoProduto = {
    produtoId: number;
    produtoNome: string;
    codigoInterno: string | null;
    precoCustoAtual: number;
    precoVendaAtual: number;
    ultimaAlteracaoEm: string | null;
    historico: {
        items: Array<{
            id: number;
            tipo: "CUSTO" | "CUSTO_CALCULADO" | "VENDA";
            valorAnterior: number;
            valorNovo: number;
            variacaoPercentual: number | null;
            dataHora: string;
            usuario: string;
            origem: string;
            motivo: string | null;
            componentesResponsaveis?: Array<{ id: number; nome: string }>;
        }>;
        page: number;
        size: number;
        totalItems: number;
        totalPages: number;
    };
};

const LIMITE_IMAGEM_ENTRADA = 10 * 1024 * 1024;
const LIMITE_IMAGEM_ARMAZENAMENTO = 2 * 1024 * 1024;
const TIPOS_IMAGEM_SUPORTADOS = new Set(["image/jpeg", "image/jpg", "image/pjpeg", "image/png", "image/webp"]);
const TIPOS_JPEG_PNG = new Set(["image/jpeg", "image/jpg", "image/pjpeg", "image/png"]);
const EXTENSOES_IMAGEM_SUPORTADAS = new Set(["jpg", "jpeg", "png", "webp"]);
const EXTENSOES_JPEG_PNG = new Set(["jpg", "jpeg", "png"]);
const TIPOS_MIME_GENERICOS = new Set(["application/octet-stream", "binary/octet-stream"]);
const TEMPO_LIMITE_UPLOAD_IMAGEM_MS = 60_000;

class ErroImagemProduto extends Error {
    constructor(mensagem: string) {
        super(mensagem);
        this.name = "ErroImagemProduto";
    }
}

class ErroCodificacaoWebpIndisponivel extends Error {
    constructor() {
        super("A codificação WebP não está disponível neste navegador.");
        this.name = "ErroCodificacaoWebpIndisponivel";
    }
}

function obterExtensaoImagem(nomeArquivo: string): string {
    const indicePonto = nomeArquivo.lastIndexOf(".");
    if (indicePonto <= 0 || indicePonto === nomeArquivo.length - 1) return "";
    return nomeArquivo.slice(indicePonto + 1).toLowerCase();
}

export function validarArquivoImagem(arquivo: File): string | null {
    if (arquivo.size <= 0) {
        return "O arquivo selecionado está vazio. Escolha uma imagem válida.";
    }

    const tipo = arquivo.type.trim().toLowerCase();
    const extensao = obterExtensaoImagem(arquivo.name);
    const tipoGenerico = !tipo || TIPOS_MIME_GENERICOS.has(tipo);
    if (!TIPOS_IMAGEM_SUPORTADOS.has(tipo) && !(tipoGenerico && EXTENSOES_IMAGEM_SUPORTADAS.has(extensao))) {
        return "Formato incompatível. Selecione uma imagem JPG, JPEG, PNG ou WebP.";
    }

    const webpDeclarado = tipo === "image/webp" || (tipoGenerico && extensao === "webp");
    if (webpDeclarado && arquivo.size > LIMITE_IMAGEM_ARMAZENAMENTO) {
        return "A imagem WebP deve ter no máximo 2 MB.";
    }

    if (arquivo.size > LIMITE_IMAGEM_ENTRADA) {
        return "A imagem JPG, JPEG ou PNG deve ter no máximo 10 MB.";
    }

    return null;
}

export function lerImagemParaPreview(arquivo: File): Promise<string> {
    return new Promise((resolve, reject) => {
        const leitor = new FileReader();
        leitor.onerror = () => reject(new Error("Não foi possível ler a imagem selecionada. Tente escolher o arquivo novamente."));
        leitor.onabort = () => reject(new Error("A leitura da imagem foi interrompida. Tente novamente."));
        leitor.onload = () => {
            if (typeof leitor.result !== "string") {
                reject(new Error("Não foi possível carregar a pré-visualização da imagem."));
                return;
            }

            const dataUrl = leitor.result;
            const imagem = new Image();
            imagem.onload = () => {
                if (imagem.naturalWidth <= 0 || imagem.naturalHeight <= 0) {
                    reject(new Error("O arquivo não pôde ser aberto como imagem. Use um JPG, PNG ou WebP válido."));
                    return;
                }
                resolve(dataUrl);
            };
            imagem.onerror = () => reject(new Error("O arquivo não pôde ser aberto como imagem. Use um JPG, PNG ou WebP válido."));
            imagem.src = dataUrl;
        };

        try {
            leitor.readAsDataURL(arquivo);
        } catch {
            reject(new Error("Não foi possível ler a imagem selecionada. Tente escolher o arquivo novamente."));
        }
    });
}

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

export async function consultarHistoricoPrecos(
    id: number,
    tipo: TipoFiltroHistoricoPreco = "TODOS",
    page = 0,
    size = 10,
    signal?: AbortSignal,
): Promise<HistoricoPrecoProduto> {
    const resposta = await api.get<HistoricoPrecoProduto>(`/produtos/${id}/historico-precos`, {
        params: { tipo, page, size },
        signal,
    });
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
    const erroValidacao = validarArquivoImagem(arquivo);
    if (erroValidacao) throw new ErroImagemProduto(erroValidacao);

    const formulario = new FormData();
    const imagemPreparada = await prepararImagemParaEnvio(arquivo);
    formulario.append("arquivo", imagemPreparada.conteudo, imagemPreparada.nome);
    const resposta = await api.post<Produto>(`/produtos/${id}/imagem`, formulario, {
        timeout: TEMPO_LIMITE_UPLOAD_IMAGEM_MS,
    });
    return resposta.data;
}

export type ProdutoGaleriaImagem = {
    id: string;
    url: string;
    posicao: number;
    principal: boolean;
    tamanhoBytes: number | null;
};

export type ProdutoGaleria = {
    produtoId: number;
    total: number;
    imagens: ProdutoGaleriaImagem[];
};

const consultasGaleriaEmAndamento = new Map<string, Promise<ProdutoGaleria>>();

export async function consultarGaleriaImagensProduto(id: number): Promise<ProdutoGaleria> {
    const sessao = obterSessao();
    const chave = sessao?.token && sessao.empresa?.id != null
        ? `${sessao.empresa.id}:${sessao.id}:${sessao.token}:${id}`
        : null;
    if (chave) {
        const existente = consultasGaleriaEmAndamento.get(chave);
        if (existente) return existente;
    }

    const consulta = api.get<ProdutoGaleria>(`/produtos/${id}/imagens`).then(resposta => resposta.data);
    if (!chave) return consulta;
    consultasGaleriaEmAndamento.set(chave, consulta);
    try {
        return await consulta;
    } finally {
        if (consultasGaleriaEmAndamento.get(chave) === consulta) consultasGaleriaEmAndamento.delete(chave);
    }
}

export async function adicionarImagemGaleriaProduto(
    id: number,
    arquivo: File,
    aoEnviar?: (percentual: number) => void,
): Promise<ProdutoGaleria> {
    return enviarImagemGaleria(id, arquivo, undefined, aoEnviar);
}

export async function substituirImagemGaleriaProduto(
    id: number,
    imagemId: string,
    arquivo: File,
    aoEnviar?: (percentual: number) => void,
): Promise<ProdutoGaleria> {
    return enviarImagemGaleria(id, arquivo, imagemId, aoEnviar);
}

async function enviarImagemGaleria(
    id: number,
    arquivo: File,
    imagemId?: string,
    aoEnviar?: (percentual: number) => void,
): Promise<ProdutoGaleria> {
    const erroValidacao = validarArquivoImagem(arquivo);
    if (erroValidacao) throw new ErroImagemProduto(erroValidacao);

    const preparada = await prepararImagemParaEnvio(arquivo);
    const formulario = new FormData();
    formulario.append("arquivo", preparada.conteudo, preparada.nome);
    const url = imagemId
        ? `/produtos/${id}/imagens/${imagemId}`
        : `/produtos/${id}/imagens`;
    const resposta = imagemId
        ? await api.put<ProdutoGaleria>(url, formulario, {
            timeout: TEMPO_LIMITE_UPLOAD_IMAGEM_MS,
            onUploadProgress: evento => aoEnviar?.(evento.total ? Math.round(evento.loaded * 100 / evento.total) : 0),
        })
        : await api.post<ProdutoGaleria>(url, formulario, {
            timeout: TEMPO_LIMITE_UPLOAD_IMAGEM_MS,
            onUploadProgress: evento => aoEnviar?.(evento.total ? Math.round(evento.loaded * 100 / evento.total) : 0),
        });
    return resposta.data;
}

export async function definirImagemPrincipalGaleria(id: number, imagemId: string): Promise<ProdutoGaleria> {
    return (await api.patch<ProdutoGaleria>(`/produtos/${id}/imagens/${imagemId}/principal`)).data;
}

export async function moverImagemComplementarGaleria(
    id: number,
    imagemId: string,
    posicao: number,
): Promise<ProdutoGaleria> {
    return (await api.patch<ProdutoGaleria>(`/produtos/${id}/imagens/${imagemId}/posicao`, null, {
        params: { posicao },
    })).data;
}

export async function removerImagemGaleria(id: number, imagemId: string): Promise<ProdutoGaleria> {
    return (await api.delete<ProdutoGaleria>(`/produtos/${id}/imagens/${imagemId}`)).data;
}

type ImagemPreparadaParaEnvio = {
    conteudo: Blob;
    nome: string;
};

async function prepararImagemParaEnvio(arquivo: File): Promise<ImagemPreparadaParaEnvio> {
    const tipo = arquivo.type.trim().toLowerCase();
    const extensao = obterExtensaoImagem(arquivo.name);
    let webpPelaAssinatura = false;

    if (tipo !== "image/webp" && (TIPOS_MIME_GENERICOS.has(tipo) || !tipo) && extensao === "webp" && arquivo.size >= 12) {
        try {
            const bytes = new Uint8Array(await arquivo.slice(0, 12).arrayBuffer());
            webpPelaAssinatura =
                String.fromCharCode(...bytes.slice(0, 4)) === "RIFF" &&
                String.fromCharCode(...bytes.slice(8, 12)) === "WEBP";
        } catch {
            webpPelaAssinatura = false;
        }
    }

    if (tipo === "image/webp" || webpPelaAssinatura) {
        return {
            conteudo: new Blob([arquivo], { type: "image/webp" }),
            nome: nomeArquivoWebp(arquivo),
        };
    }

    let imagemWebp: Blob | null = null;
    try {
        imagemWebp = await converterParaWebp(arquivo);
    } catch (erro) {
        if (!(erro instanceof ErroCodificacaoWebpIndisponivel)) throw erro;
    }

    if (imagemWebp && imagemWebp.size <= LIMITE_IMAGEM_ARMAZENAMENTO) {
        return {
            conteudo: imagemWebp,
            nome: nomeArquivoWebp(arquivo),
        };
    }

    if (podeEnviarOriginalParaConversao(arquivo)) {
        return { conteudo: arquivo, nome: arquivo.name || "produto" };
    }

    throw new ErroImagemProduto("Este navegador não conseguiu preparar a imagem para envio. Escolha um JPG, JPEG ou PNG válido.");
}

function nomeArquivoWebp(arquivo: File): string {
    return `${arquivo.name.replace(/\.[^.]+$/, "") || "produto"}.webp`;
}

function podeEnviarOriginalParaConversao(arquivo: File): boolean {
    const tipo = arquivo.type.trim().toLowerCase();
    const extensao = obterExtensaoImagem(arquivo.name);
    const tipoGenerico = !tipo || TIPOS_MIME_GENERICOS.has(tipo);
    return TIPOS_JPEG_PNG.has(tipo) || (tipoGenerico && EXTENSOES_JPEG_PNG.has(extensao));
}

type ImagemDecodificada = {
    fonte: CanvasImageSource;
    largura: number;
    altura: number;
    liberar: () => void;
};

async function decodificarImagem(arquivo: File): Promise<ImagemDecodificada> {
    if (typeof createImageBitmap === "function") {
        try {
            const bitmap = await createImageBitmap(arquivo);
            return {
                fonte: bitmap,
                largura: bitmap.width,
                altura: bitmap.height,
                liberar: () => bitmap.close(),
            };
        } catch {
            // Alguns navegadores decodificam por <img> formatos que rejeitam em createImageBitmap.
        }
    }

    let url: string;
    try {
        url = URL.createObjectURL(arquivo);
    } catch {
        throw new ErroImagemProduto("Não foi possível abrir a imagem selecionada. Tente escolher o arquivo novamente.");
    }

    const imagem = new Image();
    try {
        await new Promise<void>((resolve, reject) => {
            imagem.onload = () => resolve();
            imagem.onerror = () => reject(new ErroImagemProduto("O arquivo não pôde ser aberto como imagem. Use um JPG, PNG ou WebP válido."));
            imagem.src = url;
        });
        if (imagem.naturalWidth <= 0 || imagem.naturalHeight <= 0) {
            throw new ErroImagemProduto("O arquivo não pôde ser aberto como imagem. Use um JPG, PNG ou WebP válido.");
        }

        return {
            fonte: imagem,
            largura: imagem.naturalWidth,
            altura: imagem.naturalHeight,
            liberar: () => URL.revokeObjectURL(url),
        };
    } catch (erro) {
        URL.revokeObjectURL(url);
        if (erro instanceof ErroImagemProduto) throw erro;
        throw new ErroImagemProduto("Não foi possível abrir a imagem selecionada. Tente escolher o arquivo novamente.");
    }
}

async function converterParaWebp(arquivo: File): Promise<Blob> {
    const imagem = await decodificarImagem(arquivo);
    try {
        let canvas: HTMLCanvasElement;
        try {
            canvas = document.createElement("canvas");
            canvas.width = imagem.largura;
            canvas.height = imagem.altura;
            const contexto = canvas.getContext("2d");
            if (!contexto) throw new ErroCodificacaoWebpIndisponivel();
            contexto.drawImage(imagem.fonte, 0, 0);
        } catch {
            throw new ErroCodificacaoWebpIndisponivel();
        }

        const resultado = await new Promise<Blob>((resolve, reject) => {
            if (typeof canvas.toBlob !== "function") {
                reject(new ErroCodificacaoWebpIndisponivel());
                return;
            }
            try {
                canvas.toBlob(
                    blob => blob && blob.type === "image/webp" && blob.size > 0
                        ? resolve(blob)
                        : reject(new ErroCodificacaoWebpIndisponivel()),
                    "image/webp", 0.84,
                );
            } catch {
                reject(new ErroCodificacaoWebpIndisponivel());
            }
        });
        return resultado;
    } catch (erro) {
        if (erro instanceof ErroCodificacaoWebpIndisponivel) throw erro;
        throw new ErroCodificacaoWebpIndisponivel();
    } finally {
        imagem.liberar();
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

export async function consultarContextoConversaoKit(id: number, signal?: AbortSignal): Promise<ContextoConversaoKit> {
    const resposta = await api.get<ContextoConversaoKit>(`/produtos/${id}/conversao-kit`, { signal });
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

export function obterMensagemFalhaUploadImagem(erro: unknown, mensagemPadrao: string): string {
    if (axios.isAxiosError(erro)) {
        return obterMensagemDaApi(erro, mensagemPadrao);
    }
    if (erro instanceof ErroImagemProduto) {
        return erro.message;
    }
    return mensagemPadrao;
}
