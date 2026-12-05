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
    acao: "EDITAR_PRODUTO" | "ATIVAR_LOJA" | "REVISAR_CLASSIFICACAO" | "NENHUMA";
    confirmavel?: boolean;
};

export type PendenciaPublicacaoLoja = PendenciaPublicacao;

export type ClassificacaoOnline = {
    classificacao: "AUTOMATICA" | "PERMITIDO" | "RESTRITO";
    justificativa: string | null;
    revisorId: number | null;
    revisadoEm: string | null;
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
    classificacaoOnline?: ClassificacaoOnline;
    disponibilidade: {
        elegibilidade: { motivo: string | null; pendencias?: PendenciaPublicacao[] };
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
    pendencias?: PendenciaPublicacao[];
};

export type SituacaoProdutosLoja = "TODOS" | "PUBLICADOS" | "NAO_PUBLICADOS" | "DISPONIVEIS" | "PENDENTES" | "SEM_IMAGEM";

export type ResumoProdutosLojaVirtual = {
    publicados: number;
    naoPublicados: number;
    comAvisosOuBloqueios: number;
    semImagem: number;
};
