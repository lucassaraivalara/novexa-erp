export type MeioReembolso = "DINHEIRO" | "PIX" | "CARTAO_DEBITO" | "CARTAO_CREDITO";
export type TipoComponenteDevolucao = "ABATIMENTO_DIVIDA" | "REEMBOLSO" | "CREDITO" | "RESTAURACAO_CREDITO";
export type SituacaoDevolucao = "NENHUMA" | "PARCIAL" | "TOTAL";
export type StatusReembolsoExterno = "PENDENTE" | "CONFIRMADO" | "REJEITADO";
export type CondicaoDevolucao = "PROPRIO_PARA_REVENDA" | "AVARIADO";

export type ComponenteDevolucao = {
    tipo: TipoComponenteDevolucao;
    valor: number;
    meioReembolso: MeioReembolso | null;
    eventoCreditoId: number | null;
    reembolsoExternoId: number | null;
    statusReembolsoExterno: StatusReembolsoExterno | null;
};

export type DevolucaoResumo = {
    id: number;
    vendaId: number;
    dataHora: string;
    operador: string;
    motivo: string;
    valorReembolso: number;
};

export type Devolucao = DevolucaoResumo & {
    sessaoCaixaId: number;
    movimentacaoCaixaId: number | null;
    comprovanteNaoFiscal: boolean;
    valorAbatimento: number;
    valorCredito: number;
    valorRestauracao: number;
    itens: {
        itemVendaId: number;
        nomeProduto: string;
        quantidade: number;
        condicao: CondicaoDevolucao;
        valorElegivel: number;
        movimentacaoEstoqueId: number | null;
    }[];
    componentes: ComponenteDevolucao[];
};

export type ItemElegibilidadeDevolucao = {
    itemVendaId: number;
    produto: string;
    quantidadeOriginal: number;
    quantidadeDevolvida: number;
    quantidadeRestante: number;
    valorElegivelOriginal: number;
    valorDevolvido: number;
    valorRestante: number;
};

export type ElegibilidadeDevolucao = {
    vendaId: number;
    elegivel: boolean;
    bloqueios: string[];
    situacaoDevolucao: SituacaoDevolucao;
    valorDividaPendente: number;
    valorCreditoConsumido: number;
    clienteId: number | null;
    itens: ItemElegibilidadeDevolucao[];
};

export type ConfirmarDevolucao = {
    vendaId: number;
    sessaoCaixaId: number;
    motivo: string;
    itens: { itemVendaId: number; quantidade: string; condicao: CondicaoDevolucao }[];
    valorReembolso?: number | null;
    meioReembolso?: MeioReembolso | null;
    valorCredito?: number | null;
};

export type CreditoClienteSaldo = { clienteId: number; saldoDisponivel: number };

export type CreditoClienteEvento = {
    id: number;
    tipo: "EMISSAO" | "CONSUMO" | "RESTAURACAO" | "COMPENSACAO";
    valor: number;
    vendaOrigemId: number | null;
    vendaDestinoId: number | null;
    devolucaoId: number | null;
    dataHora: string;
    operador: string;
};
