export type LojaVirtual = {
    id: number;
    publicId: string;
    tipoIntegracao: string;
    nome: string;
    ativo: boolean;
    dataCadastro: string;
    dataAtualizacao: string;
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
    modalidadeVenda?: "INTEIRA" | "FRACIONADA" | null;
    publicado: boolean;
    exposicaoPermitida: boolean;
    motivo: string | null;
    disponibilidade: {
        elegibilidade: { motivo: string | null };
        disponibilidade?: "UNCONTROLLED" | "SOLD_OUT" | "AVAILABLE";
        quantidadeMaxima?: number;
        estoqueBaixo?: boolean;
    };
};

export type ResultadoPublicacaoLoja = {
    produtoId: number;
    sucesso: boolean;
    publicado: boolean | null;
    alterado: boolean;
    motivo: string | null;
};
