/* eslint-disable react-refresh/only-export-components -- Metadados compartilhados de navega??o com componentes lazy est?veis. */
import AccountBalanceWalletRoundedIcon from "@mui/icons-material/AccountBalanceWalletRounded";
import AccountBalanceRoundedIcon from "@mui/icons-material/AccountBalanceRounded";
import AddShoppingCartRoundedIcon from "@mui/icons-material/AddShoppingCartRounded";
import AppsRoundedIcon from "@mui/icons-material/AppsRounded";
import ArrowCircleDownRoundedIcon from "@mui/icons-material/ArrowCircleDownRounded";
import ArrowCircleUpRoundedIcon from "@mui/icons-material/ArrowCircleUpRounded";
import AssignmentReturnRoundedIcon from "@mui/icons-material/AssignmentReturnRounded";
import BusinessRoundedIcon from "@mui/icons-material/BusinessRounded";
import DashboardRoundedIcon from "@mui/icons-material/DashboardRounded";
import FactCheckRoundedIcon from "@mui/icons-material/FactCheckRounded";
import Inventory2RoundedIcon from "@mui/icons-material/Inventory2Rounded";
import LocalShippingRoundedIcon from "@mui/icons-material/LocalShippingRounded";
import MoveToInboxRoundedIcon from "@mui/icons-material/MoveToInboxRounded";
import PaymentsRoundedIcon from "@mui/icons-material/PaymentsRounded";
import PeopleAltRoundedIcon from "@mui/icons-material/PeopleAltRounded";
import PointOfSaleRoundedIcon from "@mui/icons-material/PointOfSaleRounded";
import SettingsRoundedIcon from "@mui/icons-material/SettingsRounded";
import ShoppingBagRoundedIcon from "@mui/icons-material/ShoppingBagRounded";
import StorefrontRoundedIcon from "@mui/icons-material/StorefrontRounded";
import WarehouseRoundedIcon from "@mui/icons-material/WarehouseRounded";
import { lazy, type ReactNode } from "react";
const Caixa = lazy(() => import("../pages/Financeiro/Caixa"));
const Clientes = lazy(() => import("../pages/Clientes/Clientes"));
const Dashboard = lazy(() => import("../pages/Dashboard/Dashboard"));
const Empresa = lazy(() => import("../pages/Empresa/Empresa"));
const Estoque = lazy(() => import("../pages/Estoque/Estoque"));
const Produtos = lazy(() => import("../pages/Produtos/ProdutosArea"));
const CentralVendas = lazy(() => import("../pages/Vendas/CentralVendas"));
const Devolucoes = lazy(() => import("../pages/Vendas/Devolucoes"));
const Vendas = lazy(() => import("../pages/Vendas/Vendas"));
const DadosBancarios = lazy(() => import("../pages/Financeiro/DadosBancarios"));
const FormasPagamento = lazy(() => import("../pages/Financeiro/FormasPagamento"));
const Usuarios = lazy(() => import("../pages/Usuarios/Usuarios"));
const ContasPagar = lazy(() => import("../pages/Financeiro/ContasPagar"));
const ContasReceber = lazy(() => import("../pages/Financeiro/ContasReceber"));
import ReceiptLongRoundedIcon from "@mui/icons-material/ReceiptLongRounded";
import SavingsRoundedIcon from "@mui/icons-material/SavingsRounded";
const ContasFinanceiras = lazy(() => import("../pages/Financeiro/ContasFinanceiras"));
import CreditCardRoundedIcon from "@mui/icons-material/CreditCardRounded";
const Recebiveis = lazy(() => import("../pages/Financeiro/Recebiveis"));
const ConfiguracaoRecebimentos = lazy(() => import("../pages/Configuracoes/ConfiguracaoRecebimentos"));
const Configuracoes = lazy(() => import("../pages/Configuracoes/Configuracoes"));
const CategoriasProdutos = lazy(() => import("../pages/Produtos/CategoriasProdutos"));
const Marcas = lazy(() => import("../pages/Produtos/Marcas"));
const MinhaLojaVirtual = lazy(() => import("../pages/LojaVirtual/MinhaLojaVirtual"));

export type RotaInterna = {
    caminho: string;
    busca?: string;
    titulo: string;
    icone: ReactNode;
    elemento: ReactNode;
};

// O PDV preserva seu layout operacional, fora do MainLayout.
export const rotaPdv: RotaInterna = {
    caminho: "pdv",
    titulo: "Vender",
    icone: <AddShoppingCartRoundedIcon />,
    elemento: <Vendas />,
};

const devolucoesAtivadas = import.meta.env.VITE_DEVOLUCOES_ATIVADAS === "true";

export const rotasInternas: RotaInterna[] = [
    { caminho: "configuracoes/recebimentos-caixa", titulo: "Recebimentos e Caixa", icone: <PaymentsRoundedIcon />, elemento: <ConfiguracaoRecebimentos /> },
    {
        caminho: "configuracoes/marcas-produtos",
        titulo: "Marcas",
        icone: <Inventory2RoundedIcon />,
        elemento: <Marcas />,
    },
    {
        caminho: "configuracoes/categorias-produtos",
        titulo: "Categorias de produtos",
        icone: <Inventory2RoundedIcon />,
        elemento: <CategoriasProdutos />,
    },
    {
        caminho: "configuracoes",
        titulo: "Configurações",
        icone: <SettingsRoundedIcon />,
        elemento: <Configuracoes />,
    },
    {
        caminho: "dashboard",
        titulo: "Dashboard",
        icone: <DashboardRoundedIcon />,
        elemento: <Dashboard />,
    },
    {
        caminho: "produtos",
        titulo: "Produtos",
        icone: <Inventory2RoundedIcon />,
        elemento: <Produtos />,
    },
    {
        caminho: "minha-loja-virtual",
        titulo: "Minha Loja Virtual",
        icone: <StorefrontRoundedIcon />,
        elemento: <MinhaLojaVirtual />,
    },
    {
        caminho: "clientes",
        titulo: "Clientes",
        icone: <PeopleAltRoundedIcon />,
        elemento: <Clientes />,
    },
    {
        caminho: "estoque",
        titulo: "Saldo",
        icone: <WarehouseRoundedIcon />,
        elemento: <Estoque />,
    },
    {
        caminho: "vendas",
        titulo: "Central de Vendas",
        icone: <ReceiptLongRoundedIcon />,
        elemento: <CentralVendas />,
    },
    { caminho: "devolucoes", titulo: "Devoluções", icone: <AssignmentReturnRoundedIcon />, elemento: <Devolucoes /> },
    {
        caminho: "empresa",
        titulo: "Empresas",
        icone: <BusinessRoundedIcon />,
        elemento: <Empresa />,
    },
    {
        caminho: "financeiro/caixas",
        titulo: "Caixas",
        icone: <AccountBalanceWalletRoundedIcon />,
        elemento: <Caixa />,
    },
    {
        caminho: "financeiro/contas-financeiras",
        titulo: "Contas e saldos",
        icone: <SavingsRoundedIcon />,
        elemento: <ContasFinanceiras />,
    },
    {
        caminho: "financeiro/contas-pagar",
        titulo: "Contas a Pagar",
        icone: <ReceiptLongRoundedIcon />,
        elemento: <ContasPagar />,
    },
    {
        caminho: "financeiro/contas-receber",
        titulo: "Contas a Receber",
        icone: <ReceiptLongRoundedIcon />,
        elemento: <ContasReceber />,
    },
    {
        caminho: "financeiro/recebiveis",
        titulo: "Recebimentos de cartão",
        icone: <CreditCardRoundedIcon />,
        elemento: <Recebiveis />,
    },
    {
        caminho: "financeiro/dados-bancarios",
        titulo: "Dados bancários",
        icone: <AccountBalanceRoundedIcon />,
        elemento: <DadosBancarios />,
    },
    {
        caminho: "financeiro/formas-pagamento",
        titulo: "Formas de pagamento",
        icone: <PaymentsRoundedIcon />,
        elemento: <FormasPagamento />,
    },
    {
        caminho: "usuarios",
        titulo: "Usuários",
        icone: <PeopleAltRoundedIcon />,
        elemento: <Usuarios />,
    },
].filter(rota => rota.caminho !== "devolucoes" || devolucoesAtivadas);

// O menu aponta para telas e abas existentes; o PDV mantém seu layout independente.
export type ItemMenu =
    | { tipo: "rota"; id: string; rota: RotaInterna; titulo?: string; icone?: ReactNode }
    | { tipo: "grupo"; id: string; titulo: string; icone: ReactNode; destinoDireto?: string; rodape?: boolean; filhos: Extract<ItemMenu, { tipo: "rota" }>[] };

export type AreaMenu = Extract<ItemMenu, { tipo: "grupo" }>;

const rotaCaixas = rotasInternas.find(r => r.caminho === "financeiro/caixas")!;
const rotaContasFinanceiras = rotasInternas.find(r => r.caminho === "financeiro/contas-financeiras")!;
const rotaContasPagar = rotasInternas.find(r => r.caminho === "financeiro/contas-pagar")!;
const rotaContasReceber = rotasInternas.find(r => r.caminho === "financeiro/contas-receber")!;
const rotaRecebiveis = rotasInternas.find(r => r.caminho === "financeiro/recebiveis")!;

const rotaProdutos = rotasInternas.find(r => r.caminho === "produtos")!;
const rotaMinhaLojaVirtual = rotasInternas.find(r => r.caminho === "minha-loja-virtual")!;
const rotaEstoque = rotasInternas.find(r => r.caminho === "estoque")!;

export const menuPrincipal: AreaMenu[] = [
    { tipo: "grupo", id: "inicio", titulo: "Visão geral", destinoDireto: "/dashboard", icone: <DashboardRoundedIcon />, filhos: [
        { tipo: "rota", id: "dashboard", rota: rotasInternas.find(r => r.caminho === "dashboard")! },
    ] },
    { tipo: "grupo", id: "cadastros", titulo: "Cadastros", icone: <AppsRoundedIcon />, filhos: [
        { tipo: "rota", id: "produtos", rota: rotaProdutos, icone: <Inventory2RoundedIcon /> },
        { tipo: "rota", id: "minha-loja-virtual", rota: rotaMinhaLojaVirtual, icone: <StorefrontRoundedIcon /> },
        { tipo: "rota", id: "clientes", rota: rotasInternas.find(r => r.caminho === "clientes")!, icone: <PeopleAltRoundedIcon /> },
        { tipo: "rota", id: "fornecedores", rota: { ...rotaProdutos, titulo: "Fornecedores", busca: "?aba=fornecedores", icone: <LocalShippingRoundedIcon /> }, icone: <LocalShippingRoundedIcon /> },
    ] },
    { tipo: "grupo", id: "estoque", titulo: "Estoque", icone: <WarehouseRoundedIcon />, filhos: [
        { tipo: "rota", id: "saldo", titulo: "Saldo", rota: rotaEstoque, icone: <FactCheckRoundedIcon /> },
        { tipo: "rota", id: "entradas", rota: { ...rotaEstoque, titulo: "Entradas de mercadoria", busca: "?aba=entradas", icone: <MoveToInboxRoundedIcon /> }, icone: <MoveToInboxRoundedIcon /> },
    ] },
    { tipo: "grupo", id: "vendas", titulo: "Vendas", icone: <ShoppingBagRoundedIcon />, filhos: [
        { tipo: "rota", id: "pdv", titulo: "PDV", rota: rotaPdv, icone: <PointOfSaleRoundedIcon /> },
        { tipo: "rota", id: "central-vendas", rota: rotasInternas.find(r => r.caminho === "vendas")!, icone: <ReceiptLongRoundedIcon /> },
        ...(devolucoesAtivadas ? [{ tipo: "rota" as const, id: "devolucoes", rota: rotasInternas.find(r => r.caminho === "devolucoes")!, icone: <AssignmentReturnRoundedIcon /> }] : []),
    ] },
    {
        tipo: "grupo",
        id: "financeiro",
        titulo: "Financeiro",
        icone: <AccountBalanceWalletRoundedIcon />,
        filhos: [
            { tipo: "rota", id: "caixas", titulo: "Caixas", rota: rotaCaixas, icone: <PaymentsRoundedIcon /> },
            { tipo: "rota", id: "contas-financeiras", rota: rotaContasFinanceiras, icone: <SavingsRoundedIcon /> },
            { tipo: "rota", id: "contas-pagar", titulo: "Contas a Pagar", rota: rotaContasPagar, icone: <ArrowCircleUpRoundedIcon /> },
            { tipo: "rota", id: "contas-receber", rota: rotaContasReceber, icone: <ArrowCircleDownRoundedIcon /> },
            { tipo: "rota", id: "recebiveis", rota: rotaRecebiveis, icone: <CreditCardRoundedIcon /> },
        ],
    },
    {
        tipo: "grupo",
        id: "configuracoes",
        titulo: "Configurações",
        destinoDireto: "/configuracoes",
        rodape: true,
        icone: <SettingsRoundedIcon />,
        filhos: [
            { tipo: "rota", id: "central-configuracoes", titulo: "Central de configurações", rota: rotasInternas.find(r => r.caminho === "configuracoes")! },
        ],
    },
];

export function ehRotaConfiguracao(pathname: string): boolean {
    return ["/configuracoes/recebimentos-caixa", "/configuracoes", "/configuracoes/categorias-produtos", "/configuracoes/marcas-produtos", "/empresa", "/usuarios", "/financeiro/formas-pagamento", "/financeiro/dados-bancarios"].includes(pathname);
}

export function itemMenuAtivo(item: ItemMenu, pathname: string, search = ""): boolean {
    if (item.tipo === "grupo" && item.id === "configuracoes") return ehRotaConfiguracao(pathname);
    if (item.tipo === "grupo") return item.filhos.some(filho => itemMenuAtivo(filho, pathname, search));
    if (`/${item.rota.caminho}` !== pathname) return false;
    const aba = new URLSearchParams(search).get("aba");
    const destino = new URLSearchParams(item.rota.busca).get("aba");
    if (destino) return aba === destino;
    if (pathname === "/produtos") return aba !== "fornecedores";
    if (pathname === "/estoque") return aba !== "entradas";
    return true;
}

export function obterCaminhoDaRota(rota: RotaInterna): string {
    return `/${rota.caminho}${rota.busca ?? ""}`;
}

export function obterTituloDaPagina(pathname: string, search = ""): string {
    const aba = new URLSearchParams(search).get("aba");
    if (pathname === "/produtos" && aba === "fornecedores") return "Fornecedores";
    if (pathname === "/estoque" && aba === "entradas") return "Entradas de mercadoria";
    const rota = rotasInternas.find(
        (item) => obterCaminhoDaRota(item) === pathname
    );

    return rota?.titulo ?? "Novexa ERP";
}

export type BreadcrumbPagina = {
    grupo?: string;
    grupoDestino?: string;
    pagina: string;
};

export function obterBreadcrumbDaPagina(pathname: string, search = ""): BreadcrumbPagina {
    const pagina = obterTituloDaPagina(pathname, search);
    if (pathname === "/dashboard") {
        return { pagina: "Visão geral" };
    }
    if (ehRotaConfiguracao(pathname)) {
        if (pathname === "/configuracoes") {
            return { pagina: "Configurações" };
        }
        return { grupo: "Configurações", grupoDestino: "/configuracoes", pagina };
    }
    const area = menuPrincipal.find(
        (item) => !item.destinoDireto && itemMenuAtivo(item, pathname, search)
    );
    if (area) {
        return { grupo: area.titulo, pagina };
    }
    return { pagina };
}
