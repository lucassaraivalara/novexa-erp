export type LojaVirtual = {
    id: number;
    publicId: string;
    tipoIntegracao: string;
    nome: string;
    ativo: boolean;
    dataCadastro: string;
    dataAtualizacao: string;
};

export type PendenciaPublicacao = {
    codigo: string;
    categoria: "CADASTRO" | "COMERCIAL" | "RESTRICAO" | "LOJA";
    titulo: string;
    descricao: string;
    camposResponsaveis: string[];
    orientacao: string;
    acao: "EDITAR_PRODUTO" | "ATIVAR_LOJA" | "CONFIRMAR_ELEGIBILIDADE" | "NENHUMA";
    informativo?: boolean;
    /** Alias de compatibilidade durante a transição do backend 0.3.1. */
    confirmavel?: boolean;
};

export type ElegibilidadeOnline = "APPROVED" | "RESTRICTED" | "INDETERMINATE";

export type PendenciaPublicacaoLoja = PendenciaPublicacao;

export type ProdutoLojaVirtual = {
    produtoId: number;
    nome: string;
    imagemUrl: string | null;
    categoriaId?: number | null;
    categoriaNome?: string | null;
    codigoInterno?: string | null;
    codigoBarras?: string | null;
    precoVenda?: number | null;
    unidadeMedida: string;
    publicado: boolean;
    /** Vínculo persistido ativo, mesmo quando ainda não autorizado a aparecer no catálogo. */
    publicacaoAtiva?: boolean;
    exposicaoPermitida: boolean;
    motivo: string | null;
    pendencias?: PendenciaPublicacaoLoja[];
    disponibilidade: {
        elegibilidade: {
            motivo: string | null;
            elegibilidadeOnline?: ElegibilidadeOnline;
            motivoElegibilidade?: string;
            pendencias?: PendenciaPublicacao[];
        };
        disponibilidade?: "UNCONTROLLED" | "SOLD_OUT" | "AVAILABLE" | null;
        quantidadeMaxima?: number;
        estoqueBaixo?: boolean;
    } | null;
};

export type ResultadoConfirmacaoElegibilidade = {
    produtoId: number;
    sucesso: boolean;
    alterado: boolean;
    elegibilidadeOnline: ElegibilidadeOnline;
    motivoElegibilidade: string;
};

export type ResultadoPublicacaoLoja = {
    produtoId: number;
    sucesso: boolean;
    publicado: boolean | null;
    alterado: boolean;
    motivo: string | null;
    pendencias?: PendenciaPublicacao[];
};

export type SituacaoProdutosLoja = "TODOS" | "PUBLICADOS" | "NAO_PUBLICADOS" | "DISPONIVEIS" | "PENDENTES" | "SEM_IMAGEM";

export type ResumoProdutosLojaVirtual = {
    publicados: number;
    naoPublicados: number;
    comAvisosOuBloqueios: number;
    semImagem: number;
};
