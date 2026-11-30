export type LojaVirtual = {
    id: number;
    publicId: string;
    tipoIntegracao: string;
    nome: string;
    ativo: boolean;
    dataCadastro: string;
    dataAtualizacao: string;
};

export type PendenciaPublicacaoLoja = {
    codigo: string;
    categoria: "CADASTRO" | "COMERCIAL" | "RESTRICAO" | "LOJA";
    titulo: string;
    descricao: string;
    camposResponsaveis: string[];
    orientacao: string;
    acao: "EDITAR_PRODUTO" | "ATIVAR_LOJA" | "NENHUMA";
};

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
    exposicaoPermitida: boolean;
    motivo: string | null;
    pendencias?: PendenciaPublicacaoLoja[];
    disponibilidade: {
        elegibilidade: { motivo: string | null };
        disponibilidade?: "UNCONTROLLED" | "SOLD_OUT" | "AVAILABLE" | null;
        quantidadeMaxima?: number;
        estoqueBaixo?: boolean;
    } | null;
};

export type ResultadoPublicacaoLoja = {
    produtoId: number;
    sucesso: boolean;
    publicado: boolean | null;
    alterado: boolean;
    motivo: string | null;
};
