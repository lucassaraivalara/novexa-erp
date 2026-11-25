import { useCallback, useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import AddShoppingCartRoundedIcon from "@mui/icons-material/AddShoppingCartRounded";
import CancelOutlinedIcon from "@mui/icons-material/CancelOutlined";
import VisibilityOutlinedIcon from "@mui/icons-material/VisibilityOutlined";
import AssignmentReturnRoundedIcon from "@mui/icons-material/AssignmentReturnRounded";
import OpenInNewRoundedIcon from "@mui/icons-material/OpenInNewRounded";
import ReceiptLongRoundedIcon from "@mui/icons-material/ReceiptLongRounded";
import FilterAltOffRoundedIcon from "@mui/icons-material/FilterAltOffRounded";
import ArrowUpwardRoundedIcon from "@mui/icons-material/ArrowUpwardRounded";
import ArrowDownwardRoundedIcon from "@mui/icons-material/ArrowDownwardRounded";
import KeyboardArrowDownRoundedIcon from "@mui/icons-material/KeyboardArrowDownRounded";
import KeyboardArrowUpRoundedIcon from "@mui/icons-material/KeyboardArrowUpRounded";
import {
    Alert,
    Box,
    Button,
    Chip,
    CircularProgress,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    IconButton,
    MenuItem,
    Paper,
    Snackbar,
    Stack,
    Tab,
    Tabs,
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TablePagination,
    TableRow,
    TextField,
    Tooltip,
    Typography,
    useMediaQuery,
    useTheme,
} from "@mui/material";
import PageContainer from "../../components/layout/PageContainer";
import PageHeader from "../../components/ui/PageHeader";
import PageFilters from "../../components/ui/PageFilters";
import EmptyState from "../../components/ui/EmptyState";
import LoadingState from "../../components/ui/LoadingState";
import AppTable, { type AcaoTabela, type Coluna } from "../../components/ui/AppTable";
import ClienteAutocomplete from "../../components/clientes/ClienteAutocomplete";
import StatusChip from "../../components/ui/StatusChip";
import VendaExpandida, { type ConsultaVenda } from "./VendaExpandida";
import HistoricoDevolucoesVenda from "./HistoricoDevolucoesVenda";
import NovaDevolucaoDialog from "./NovaDevolucaoDialog";
import AnaliseVendas from "./AnaliseVendas";
import { listarRecebiveis, mensagemRecebivel } from "../../services/recebivelService";
import type { Recebivel, StatusRecebivel } from "../../types/recebivel";
import { formatarData, rotulosStatus as rotulosContaReceber } from "../Financeiro/contaReceberUtils";
import {
    buscarVenda,
    cancelarVenda,
    confirmarRecebimentoPix,
    listarPagamentosVenda,
    mensagemConfirmacaoPix,
    type PagamentoVenda,
    listarVendasPaginado,
    mensagemVenda,
    type VendaDetalhe,
    type VendaResumo,
} from "../../services/vendaService";
import type { PaginaResponse } from "../../types/paginacao";
import type { Cliente } from "../../types/cliente";
import { obterSessao } from "../../utils/auth/sessao";
import { podeExecutarAcaoGerencial } from "../../utils/auth/perfis";
import {
    criarParametrosVenda,
    dataHoraVenda,
    filtrosIniciais,
    moedaVenda,
    podeCancelarVenda,
    rotulosPagamento,
    rotulosStatus,
    type FiltrosCentralVendas,
} from "./centralVendasUtils";

const corStatus = (status: VendaResumo["status"]) =>
    status === "FATURADA" ? "success" : status === "CANCELADA" ? "default" : "warning";
const rotulosRecebivel: Record<StatusRecebivel, string> = {
    PENDENTE: "Aguardando liquidação", LIQUIDADO: "Liquidado", CANCELADO: "Cancelado",
};

type CampoOrdenacaoVenda = "id" | "dataHora" | "total" | "status";

export default function CentralVendas() {
    const [parametros, setParametros] = useSearchParams();
    const [consultaKey, reiniciarConsulta] = useState(0);
    const [consultaSolicitada, setConsultaSolicitada] = useState<FiltrosCentralVendas>();
    const gerencial = podeExecutarAcaoGerencial(obterSessao()?.perfil);
    const analise = parametros.get("aba") === "analise" && !parametros.has("vendaId");
    return <PageContainer>
        <PageHeader titulo={analise ? "Análise de vendas" : "Central de Vendas"}
            descricao={analise ? "Entenda o resultado da sua loja e o que mais vende." : "Acompanhe suas vendas, itens e pagamentos."}
            acaoPrincipal={analise ? undefined : <Button component={Link} to="/pdv" variant="contained" startIcon={<AddShoppingCartRoundedIcon />}>Nova venda</Button>}
            sx={{ "& h1": { fontSize: 28 }, gap: 1.5 }} />
        <Tabs value={analise ? "analise" : "consulta"} aria-label="Visões da Central de Vendas" sx={{ borderBottom: 1, borderColor: "divider" }}
            onChange={(_, aba: string) => { const novos = new URLSearchParams(parametros); novos.delete("vendaId"); if (aba === "analise") novos.set("aba", aba); else novos.delete("aba"); setParametros(novos); }}>
            <Tab id="central-tab-consulta" aria-controls="central-painel-consulta" value="consulta" label="Consulta" />
            {(gerencial || analise) && <Tab id="central-tab-analise" aria-controls="central-painel-analise" value="analise" label="Análise de vendas" />}
        </Tabs>
        <ConsultaVendas key={consultaKey} ativa={!analise} filtrosSolicitados={consultaSolicitada} />
        {analise && <Box role="tabpanel" id="central-painel-analise" aria-labelledby="central-tab-analise">{gerencial ? <AnaliseVendas onVerVendas={periodo => {
            setConsultaSolicitada({ ...filtrosIniciais, ...periodo, status: "FATURADA", referenciaData: "FATURAMENTO" });
            reiniciarConsulta(v => v + 1);
        }} /> : <Alert severity="warning">A análise de vendas é restrita a administradores e gerentes.</Alert>}</Box>}
    </PageContainer>;
}

function ConsultaVendas({ ativa, filtrosSolicitados }: { ativa: boolean; filtrosSolicitados?: FiltrosCentralVendas }) {
    const theme = useTheme();
    const mobile = useMediaQuery(theme.breakpoints.down("md"));
    const compacto = useMediaQuery(theme.breakpoints.down("lg"));
    const [parametros, setParametros] = useSearchParams();
    const vendaIdParametro = parametros.get("vendaId");
    const vendaId = vendaIdParametro && /^[1-9]\d*$/.test(vendaIdParametro) && Number.isSafeInteger(Number(vendaIdParametro))
        ? Number(vendaIdParametro) : null;
    const podeCancelar = podeExecutarAcaoGerencial(obterSessao()?.perfil);
    const [vendas, setVendas] = useState<VendaResumo[]>([]);
    const [clienteSelecionado, setClienteSelecionado] = useState<Cliente | null>(null);
    const [filtros, setFiltros] = useState<FiltrosCentralVendas>(() => filtrosSolicitados ?? ({ ...filtrosIniciais,
        dataInicial: parametros.get("dataInicial") ?? "", dataFinal: parametros.get("dataFinal") ?? "",
        referenciaData: parametros.get("referenciaData") === "FATURAMENTO" ? "FATURAMENTO" : undefined,
        status: (["FATURADA", "ABERTA", "CANCELADA"].includes(parametros.get("status") ?? "") ? parametros.get("status") : filtrosIniciais.status) as FiltrosCentralVendas["status"],
    }));
    const [pagina, setPagina] = useState(0);
    const [porPagina, setPorPagina] = useState(25);
    const [ordenacao, setOrdenacao] = useState<{ campo: CampoOrdenacaoVenda; direcao: "asc" | "desc" }>({
        campo: "dataHora",
        direcao: "desc",
    });
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [selecionada, setSelecionada] = useState<{ id: number; nomeCliente?: string | null } | null>(null);
    const [detalhe, setDetalhe] = useState<VendaDetalhe | null>(null);
    const [erroDetalhe, setErroDetalhe] = useState("");
    const [carregandoDetalhe, setCarregandoDetalhe] = useState(false);
    const [vendaParaCancelar, setVendaParaCancelar] = useState<VendaResumo | null>(null);
    const [erroCancelamento, setErroCancelamento] = useState("");
    const [cancelando, setCancelando] = useState<number | null>(null);
    const [totalItems, setTotalItems] = useState(0);
    const [sucesso, setSucesso] = useState(false);
    const [pagamentos, setPagamentos] = useState<PagamentoVenda[]>([]);
    const [erroPagamentos, setErroPagamentos] = useState("");
    const [recebiveis, setRecebiveis] = useState<{ vendaId: number; items: Recebivel[]; erro: string } | null>(null);
    const [tentativaRecebiveis, setTentativaRecebiveis] = useState(0);
    const [pixParaConfirmar, setPixParaConfirmar] = useState<PagamentoVenda | null>(null);
    const [confirmandoPix, setConfirmandoPix] = useState(false);
    const [erroPix, setErroPix] = useState("");
    const [sucessoPix, setSucessoPix] = useState(false);
    const [expandida, setExpandida] = useState<number | null>(null);
    const [devolucaoPreparar, setDevolucaoPreparar] = useState<number | null>(null);
    const [atualizacaoDevolucao, setAtualizacaoDevolucao] = useState(0);
    const [consultas] = useState(() => new Map<number, ConsultaVenda>());
    const [, atualizarContagemItens] = useState(0);
    const consultaCarregada = useCallback(() => atualizarContagemItens(v => v + 1), []);

    const carregarVendas = useCallback(async (signal?: AbortSignal) => {
        if (!ativa) return;
        setCarregando(true);
        setErro("");
        try {
            const response: PaginaResponse<VendaResumo> = await listarVendasPaginado(
                criarParametrosVenda(filtros),
                pagina,
                porPagina,
                `${ordenacao.campo},${ordenacao.direcao}`,
                signal
            );
            if (signal?.aborted) return;
            setVendas(response.items);
            setTotalItems(response.totalItems);
            if (pagina > 0 && !response.items.length) setPagina(Math.max(0, response.totalPages - 1));
        } catch (e) {
            if (!signal?.aborted) setErro(mensagemVenda(e, "Não foi possível carregar as vendas."));
        } finally {
            if (!signal?.aborted) setCarregando(false);
        }
    }, [filtros, pagina, porPagina, ordenacao, ativa]);

    useEffect(() => {
        if (!ativa) return;
        const controller = new AbortController();
        const timer = setTimeout(() => void carregarVendas(controller.signal), 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [carregarVendas, ativa]);

    function alterarFiltro<K extends keyof FiltrosCentralVendas>(campo: K, valor: FiltrosCentralVendas[K]) {
        setExpandida(null);
        setFiltros(atuais => ({ ...atuais, [campo]: valor }));
        setPagina(0);
    }

    const visualizar = useCallback(async (venda: { id: number; nomeCliente?: string | null }, signal?: AbortSignal) => {
        setSelecionada(venda);
        setDetalhe(null);
        setPagamentos([]);
        setRecebiveis(null);
        setErroPagamentos("");
        setCarregandoDetalhe(true);
        setErroDetalhe("");
        try {
            const resposta = await buscarVenda(venda.id, signal);
            if (signal?.aborted) return;
            setDetalhe(resposta);
            try {
                const respostaPagamentos = await listarPagamentosVenda(venda.id, signal);
                if (!signal?.aborted) setPagamentos(respostaPagamentos);
            } catch (e) {
                if (!signal?.aborted) setErroPagamentos(mensagemVenda(e, "Não foi possível carregar os pagamentos."));
            }
        } catch (e) {
            if (!signal?.aborted) {
                setErroDetalhe(mensagemVenda(e, "Não foi possível carregar os detalhes da venda."));
                setSelecionada(null);
            }
        } finally {
            if (!signal?.aborted) setCarregandoDetalhe(false);
        }
    }, []);

    useEffect(() => {
        if (vendaId === null) return;
        const controller = new AbortController();
        const timer = setTimeout(() => void visualizar({ id: vendaId }, controller.signal), 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [vendaId, visualizar]);

    const idDetalhe = selecionada?.id;
    const temCartao = pagamentos.some(p => p.formaPagamento === "CARTAO_DEBITO" || p.formaPagamento === "CARTAO_CREDITO");
    useEffect(() => {
        if (!idDetalhe || !temCartao || carregandoDetalhe) return;
        const controller = new AbortController();
        const timer = setTimeout(async () => {
            setRecebiveis(null);
            try {
                const items: Recebivel[] = [];
                let page = 0;
                let totalPages;
                do {
                    const resposta = await listarRecebiveis({ vendaId: idDetalhe, page, size: 25, sort: "id,asc" }, controller.signal);
                    if (controller.signal.aborted) return;
                    items.push(...resposta.items);
                    totalPages = resposta.totalPages;
                    page++;
                } while (page < totalPages);
                setRecebiveis({ vendaId: idDetalhe, items, erro: "" });
            } catch (e) {
                if (!controller.signal.aborted) setRecebiveis({ vendaId: idDetalhe, items: [],
                    erro: mensagemRecebivel(e, "Não foi possível consultar os recebimentos de cartão.") });
            }
        }, 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [idDetalhe, temCartao, carregandoDetalhe, detalhe?.status, tentativaRecebiveis]);

    function fecharDetalhe() {
        setSelecionada(null);
        if (parametros.has("vendaId")) {
            const novos = new URLSearchParams(parametros);
            novos.delete("vendaId");
            setParametros(novos, { replace: true });
        }
    }

    async function confirmarPix() {
        if (!pixParaConfirmar || confirmandoPix) return;
        setConfirmandoPix(true);
        setErroPix("");
        try {
            const confirmado = await confirmarRecebimentoPix(pixParaConfirmar.id);
            consultas.delete(confirmado.vendaId);
            setExpandida(null);
            setPagamentos(atuais => atuais.map(p => p.id === confirmado.id ? confirmado : p));
            setPixParaConfirmar(null);
            setSucessoPix(true);
            try {
                setPagamentos(await listarPagamentosVenda(confirmado.vendaId));
                setDetalhe(await buscarVenda(confirmado.vendaId));
                setErroPagamentos("");
            } catch (e) {
                setErroPagamentos(mensagemVenda(e, "Recebimento confirmado, mas não foi possível atualizar os detalhes."));
            }
        } catch (e) {
            setErroPix(mensagemConfirmacaoPix(e));
        } finally {
            setConfirmandoPix(false);
        }
    }

    function solicitarCancelamento(venda: VendaResumo) {
        if (!podeCancelarVenda(venda.status)) return;
        setErroCancelamento("");
        setVendaParaCancelar(venda);
    }

    async function confirmarCancelamento() {
        const venda = vendaParaCancelar;
        if (!venda || !podeCancelarVenda(venda.status) || cancelando !== null) return;
        setCancelando(venda.id);
        setErroCancelamento("");
        try {
            const cancelada = await cancelarVenda(venda.id);
            consultas.delete(venda.id);
            setExpandida(null);
            setVendas(atuais => atuais.map(atual => atual.id === venda.id
                ? { ...atual, status: "CANCELADA" }
                : atual));
            if (selecionada?.id === venda.id) {
                setSelecionada(atual => atual ? { ...atual, status: "CANCELADA" } : null);
                setDetalhe(cancelada);
            }
            setVendaParaCancelar(null);
            setSucesso(true);
            await carregarVendas();
        } catch (e) {
            setErroCancelamento(mensagemVenda(e, "Não foi possível cancelar a venda."));
        } finally {
            setCancelando(null);
        }
    }

    function botaoExpansao(venda: VendaResumo) {
        const aberta = expandida === venda.id;
        return <Tooltip title={aberta ? "Recolher venda" : "Consultar itens e pagamentos"}>
            <IconButton size="small" aria-label={`${aberta ? "Recolher" : "Expandir"} venda #${venda.id}`}
                aria-expanded={aberta} aria-controls={aberta ? `venda-expandida-${venda.id}` : undefined}
                onClick={() => setExpandida(aberta ? null : venda.id)}
                sx={{ width: 36, height: 36, color: aberta ? "primary.main" : "text.secondary",
                    "&.Mui-focusVisible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 } }}>
                {aberta ? <KeyboardArrowUpRoundedIcon /> : <KeyboardArrowDownRoundedIcon />}
            </IconButton>
        </Tooltip>;
    }
    const detalheInline = (venda: VendaResumo) => expandida === venda.id
        ? <VendaExpandida key={`${venda.id}-${venda.status}`} venda={venda} cache={consultas} onCarregado={consultaCarregada} /> : null;

    const colunas: Coluna<VendaResumo>[] = [
        { campo: "expandir", cabecalho: "", largura: compacto ? 44 : 48, render: (_, venda) => botaoExpansao(venda) },
        { campo: "id", cabecalho: "Venda", largura: compacto ? 100 : 85, ordenavel: true,
            render: (valor, venda) => <><Typography variant="body2" sx={{ fontWeight: 600 }}>#{String(valor)}</Typography>
                <Typography variant="caption" color="text.secondary" sx={{ display: { lg: "none" }, fontSize: 11 }}>{venda.sessaoCaixaId ? `Sessão #${venda.sessaoCaixaId}` : "Sem sessão"}</Typography></> },
        { campo: "dataHora", cabecalho: "Data / hora", largura: compacto ? 112 : 150, ordenavel: true,
            render: valor => <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: "normal" }}>{dataHoraVenda(String(valor))}</Typography> },
        { campo: "nomeCliente", cabecalho: "Cliente", render: valor => <Typography variant="body2" title={String(valor || "Consumidor final")}
            sx={{ display: "-webkit-box", WebkitLineClamp: 2, WebkitBoxOrient: "vertical", overflow: "hidden", overflowWrap: "anywhere" }}>{String(valor || "Consumidor final")}</Typography> },
        ...(!compacto ? [{ campo: "itens", cabecalho: "Itens", largura: 55, alinhar: "right", render: (_, venda) =>
            <Tooltip title="Quantidade de linhas de itens, consultada ao expandir a venda">
                <Typography component="span" variant="body2" color="text.secondary">{consultas.get(venda.id)?.detalhe.itens.length ?? "—"}</Typography>
            </Tooltip> } satisfies Coluna<VendaResumo>] : []),
        { campo: "total", cabecalho: "Total", largura: compacto ? 110 : 125, alinhar: "right", ordenavel: true,
            render: valor => <Typography component="span" variant="body2" sx={{ fontWeight: 700, fontSize: 15, fontVariantNumeric: "tabular-nums" }}>{moedaVenda(Number(valor))}</Typography> },
        { campo: "status", cabecalho: "Status", largura: compacto ? 100 : 115, ordenavel: true,
            render: (_, venda) => <StatusChip status={venda.status} label={rotulosStatus[venda.status]} /> },
        ...(!compacto ? [{ campo: "sessaoCaixaId", cabecalho: "Caixa / sessão", largura: 125,
            render: valor => <Typography variant="body2" color="text.secondary">{valor ? `Sessão #${valor}` : "—"}</Typography> } satisfies Coluna<VendaResumo>] : []),
    ];

    const acoes: AcaoTabela<VendaResumo>[] = [
        {
            rotulo: "Visualizar detalhes",
            tooltip: "Visualizar detalhes",
            cor: "primary",
            icone: <VisibilityOutlinedIcon fontSize="small" />,
            onClick: venda => void visualizar(venda),
            desabilitado: venda => carregandoDetalhe || cancelando === venda.id,
        },
        {
            rotulo: "Devolver",
            tooltip: "Iniciar devolução desta venda",
            icone: <AssignmentReturnRoundedIcon fontSize="small" />,
            onClick: venda => setDevolucaoPreparar(venda.id),
            desabilitado: venda => venda.status !== "FATURADA" || cancelando !== null,
            cor: "inherit",
        },
        ...(podeCancelar ? [{
            rotulo: "Cancelar venda",
            tooltip: "Cancelar venda",
            icone: <CancelOutlinedIcon fontSize="small" />,
            onClick: solicitarCancelamento,
            desabilitado: venda => !podeCancelarVenda(venda.status) || cancelando !== null,
            cor: "inherit",
        } satisfies AcaoTabela<VendaResumo>] : []),
    ];

    const pagamentosRegistrados = pagamentos.reduce<PagamentoVenda[]>((registrados, pagamento) => {
        // A prazo pertence a ContaReceber, nunca aos pagamentos imediatos.
        if (pagamento.status === "REGISTRADO" && Object.hasOwn(rotulosPagamento, pagamento.formaPagamento)) registrados.push(pagamento);
        return registrados;
    }, []);
    const pagoAgora = pagamentosRegistrados.reduce((total, pagamento) => total + pagamento.valor, 0);
    const aReceber = detalhe?.contasReceber?.reduce((total, conta) => total + conta.saldo, 0) ?? 0;

    const ordenar = (campo: string) => { setExpandida(null); setPagina(0); setOrdenacao(atual => ({
        campo: campo as CampoOrdenacaoVenda,
        direcao: atual.campo === campo && atual.direcao === "asc" ? "desc" : "asc",
    })); };
    const paginacao = { pagina, linhasPorPagina: porPagina, total: totalItems,
        onPageChange: (novaPagina: number) => { setExpandida(null); setPagina(novaPagina); },
        onRowsPerPageChange: (linhasPorPagina: number) => { setExpandida(null); setPorPagina(linhasPorPagina); setPagina(0); },
        opcoesLinhasPorPagina: [10, 25, 50] };
    const vazio = { titulo: "Nenhuma venda encontrada", descricao: "Ajuste os filtros ou inicie uma nova venda." };
    const temFiltros = Object.values(filtros).some(Boolean);

    return <Stack role="tabpanel" id="central-painel-consulta" aria-labelledby="central-tab-consulta" spacing={2} sx={{ display: ativa ? "flex" : "none" }}>

        {erro && <Alert severity="error" action={<Button color="inherit" onClick={() => void carregarVendas()}>Tentar novamente</Button>}>{erro}</Alert>}
        {erroDetalhe && <Alert severity="error" action={vendaId !== null
            ? <Button color="inherit" onClick={() => void visualizar({ id: vendaId })}>Tentar novamente</Button> : undefined}>{erroDetalhe}</Alert>}

        <PageFilters>
            <Box sx={{ display: "grid", width: "100%", minWidth: 0, gap: 1.5, alignItems: "start",
                gridTemplateColumns: { xs: "minmax(0, 1fr)", sm: "repeat(2, minmax(0, 1fr))", md: "repeat(3, minmax(0, 1fr)) 44px", lg: "150px 165px 165px minmax(180px, 1fr) 44px" } }}>
                <TextField select fullWidth size="small" label="Status" value={filtros.status}
                    onChange={evento => alterarFiltro("status", evento.target.value as FiltrosCentralVendas["status"])}>
                    <MenuItem value="">Todos</MenuItem>
                    <MenuItem value="ABERTA">Aberta</MenuItem>
                    <MenuItem value="FATURADA">Faturada</MenuItem>
                    <MenuItem value="CANCELADA">Cancelada</MenuItem>
                </TextField>
                <TextField fullWidth size="small" type="date" label={filtros.referenciaData ? "Faturamento inicial" : "Data inicial"} value={filtros.dataInicial}
                    slotProps={{ inputLabel: { shrink: true } }}
                    onChange={evento => alterarFiltro("dataInicial", evento.target.value)} />
                <TextField fullWidth size="small" type="date" label={filtros.referenciaData ? "Faturamento final" : "Data final"} value={filtros.dataFinal}
                    slotProps={{ inputLabel: { shrink: true } }}
                    onChange={evento => alterarFiltro("dataFinal", evento.target.value)} />
                <Box sx={{ minWidth: 0, gridColumn: { sm: "1 / -1", md: "1 / 4", lg: "auto" } }}>
                <ClienteAutocomplete size="small" label="Cliente" placeholder="Buscar cliente..." minWidth={0}
                    incluirInativos value={clienteSelecionado} onChange={cliente => {
                        setClienteSelecionado(cliente);
                        alterarFiltro("clienteId", cliente ? String(cliente.id) : "");
                    }} />
                </Box>
                <Tooltip title="Limpar filtros"><span><IconButton aria-label="Limpar filtros" disabled={!temFiltros}
                    onClick={() => { setExpandida(null); setFiltros({ ...filtrosIniciais, status: "" }); setClienteSelecionado(null); setPagina(0); }}
                    sx={{ width: 44, height: 40, border: 1, borderColor: "divider", borderRadius: "6px" }}><FilterAltOffRoundedIcon /></IconButton></span></Tooltip>
            </Box>
        </PageFilters>

        <Stack direction="row" sx={{ justifyContent: "space-between", gap: 1, flexWrap: "wrap", alignItems: "baseline" }}>
            <Typography component="h2" variant="subtitle2">Vendas <Typography component="span" variant="body2" color="text.secondary" aria-live="polite">{carregando ? "· Carregando…" : `· ${totalItems} ${totalItems === 1 ? "encontrada" : "encontradas"}`}</Typography></Typography>
            <Typography variant="caption" color="text.secondary">Expanda uma venda para consultar itens e pagamentos.</Typography>
        </Stack>

        {mobile ? <Paper data-app-table variant="outlined" sx={{ minWidth: 0, overflow: "hidden" }}>
            <Stack direction="row" sx={{ p: 1.5, gap: 1, alignItems: "center", borderBottom: 1, borderColor: "divider" }}>
                <TextField select fullWidth size="small" label="Ordenar por" value={ordenacao.campo} onChange={e => ordenar(e.target.value)}>
                    {colunas.flatMap(c => c.ordenavel ? [<MenuItem key={String(c.campo)} value={String(c.campo)}>{c.cabecalho}</MenuItem>] : [])}
                </TextField>
                <Tooltip title={ordenacao.direcao === "asc" ? "Ordem crescente" : "Ordem decrescente"}>
                    <IconButton aria-label={ordenacao.direcao === "asc" ? "Ordem crescente" : "Ordem decrescente"}
                        onClick={() => ordenar(ordenacao.campo)} sx={{ width: 44, height: 44, flexShrink: 0 }}>
                        {ordenacao.direcao === "asc" ? <ArrowUpwardRoundedIcon /> : <ArrowDownwardRoundedIcon />}
                    </IconButton>
                </Tooltip>
            </Stack>
            {carregando ? <LoadingState tamanho="pequeno" mensagem="Carregando dados…" />
                : !vendas.length ? <EmptyState {...vazio} icone={<ReceiptLongRoundedIcon />} />
                    : vendas.map(venda => <Box component="article" aria-label={`Venda #${venda.id}`} key={venda.id}
                        sx={{ borderBottom: 1, borderColor: "divider", overflowWrap: "anywhere", bgcolor: expandida === venda.id ? "action.selected" : undefined }}>
                        <Box sx={{ p: 1.5 }}>
                        <Stack direction="row" sx={{ justifyContent: "space-between", gap: 1, alignItems: "center" }}>
                            <Stack direction="row" sx={{ gap: 0.5, alignItems: "center" }}>{botaoExpansao(venda)}<Typography variant="subtitle2">#{venda.id}</Typography></Stack>
                            <StatusChip status={venda.status} label={rotulosStatus[venda.status]} />
                        </Stack>
                        <Typography variant="body2" sx={{ mt: 1, fontWeight: 500 }}>{venda.nomeCliente || "Consumidor final"}</Typography>
                        <Typography variant="caption" color="text.secondary">{dataHoraVenda(venda.dataHora)}</Typography>
                        <Stack direction="row" sx={{ mt: 1.25, justifyContent: "space-between", gap: 1, alignItems: "center", flexWrap: "wrap" }}>
                            <Typography variant="caption" color="text.secondary">{venda.sessaoCaixaId ? `Sessão #${venda.sessaoCaixaId}` : "Sem sessão"}</Typography>
                            <Box sx={{ textAlign: "right", ml: "auto" }}><Typography variant="caption" color="text.secondary">Total</Typography>
                                <Typography variant="body1" sx={{ fontWeight: 700, fontVariantNumeric: "tabular-nums" }}>{moedaVenda(venda.total)}</Typography></Box>
                        </Stack>
                        <Stack direction="row" sx={{ mt: 1, gap: 1 }}>
                            {acoes.map(acao => <Tooltip key={acao.rotulo} title={acao.tooltip ?? acao.rotulo}><span>
                                <IconButton aria-label={acao.rotulo} color={acao.cor ?? "inherit"} onClick={() => acao.onClick(venda)}
                                    disabled={acao.desabilitado?.(venda)} sx={{ width: 44, height: 44, border: 1,
                                        borderColor: acao.cor === "error" ? "error.light" : "divider", borderRadius: "6px" }}>
                                    {acao.icone}
                                </IconButton>
                            </span></Tooltip>)}
                        </Stack>
                        </Box>
                        {detalheInline(venda)}
                    </Box>)}
            <Box component="footer" aria-label="Contagem e paginação da tabela" sx={{ p: 1.5 }}>
                <Typography variant="caption" color="text.secondary" aria-live="polite">
                    {totalItems ? pagina * porPagina + 1 : 0}–{Math.min((pagina + 1) * porPagina, totalItems)} de {totalItems}
                </Typography>
                <TablePagination component="div" count={totalItems} page={pagina} rowsPerPage={porPagina}
                    rowsPerPageOptions={paginacao.opcoesLinhasPorPagina} onPageChange={(_, p) => paginacao.onPageChange(p)}
                    onRowsPerPageChange={e => paginacao.onRowsPerPageChange(Number(e.target.value))}
                    labelRowsPerPage="Itens por página" labelDisplayedRows={() => ""}
                    getItemAriaLabel={tipo => tipo === "next" ? "Próxima página" : "Página anterior"}
                    sx={{ "& .MuiTablePagination-toolbar": { px: 0, minHeight: 44, flexWrap: "wrap", gap: 0.5 },
                        "& .MuiTablePagination-selectLabel": { fontSize: 12 }, "& .MuiTablePagination-actions": { ml: "auto" },
                        "& .MuiTablePagination-spacer": { display: "none" }, "& .MuiIconButton-root": { width: 44, height: 44 } }} />
            </Box>
        </Paper> : <AppTable colunas={colunas} linhas={vendas} carregando={carregando} compacta ordenacaoComIcone
            obterChaveLinha={venda => venda.id} minWidth={0} acoes={acoes} ordenacaoRemota
            ordenacao={{ ...ordenacao, onSort: ordenar }} paginacao={paginacao}
            vazio={{ ...vazio, icone: <ReceiptLongRoundedIcon /> }} detalheLinha={detalheInline}
            sx={{ "& tbody > tr > td:nth-of-type(4)": { whiteSpace: "normal", overflowWrap: "anywhere" },
                "& tbody > tr > td:first-of-type": { px: 0.75 },
                "& > .MuiTableContainer-root > table > thead > tr > th": { px: { md: 1, lg: 1.5 } },
                "& > .MuiTableContainer-root > table > thead > tr > th:last-of-type": { width: { md: acoes.length * 36 + 16, lg: acoes.length * 44 + 16 } } }} />}

        <Dialog open={vendaParaCancelar !== null} fullWidth maxWidth="xs"
            onClose={cancelando !== null ? undefined : () => setVendaParaCancelar(null)}
            aria-labelledby="cancelar-venda-titulo" aria-describedby="cancelar-venda-descricao">
            <DialogTitle id="cancelar-venda-titulo">Cancelar venda #{vendaParaCancelar?.id}?</DialogTitle>
            <DialogContent dividers>
                <Stack spacing={2}>
                    <Typography id="cancelar-venda-descricao">
                        A venda será preservada como cancelada. O sistema reverterá o estoque e os efeitos financeiros registrados.
                    </Typography>
                    {erroCancelamento && <Alert severity="error">{erroCancelamento}</Alert>}
                </Stack>
            </DialogContent>
            <DialogActions>
                <Button type="button" onClick={() => setVendaParaCancelar(null)} disabled={cancelando !== null}>Voltar</Button>
                <Button type="button" color="error" variant="contained" onClick={() => void confirmarCancelamento()}
                    disabled={cancelando !== null}
                    startIcon={cancelando !== null ? <CircularProgress size={18} color="inherit" /> : <CancelOutlinedIcon />}>
                    {cancelando !== null ? "Cancelando…" : "Cancelar venda"}
                </Button>
            </DialogActions>
        </Dialog>

        <Dialog open={selecionada !== null} fullWidth maxWidth="md"
            onClose={carregandoDetalhe || confirmandoPix ? undefined : fecharDetalhe} aria-labelledby="detalhe-venda-titulo">
            <DialogTitle id="detalhe-venda-titulo">Venda #{selecionada?.id}</DialogTitle>
            <DialogContent dividers>
                {carregandoDetalhe || !detalhe ? <Typography color="text.secondary">Carregando detalhes…</Typography> : <Stack spacing={2}>
                    <Stack component="section" aria-label="Situação comercial da venda" direction="row" sx={{ alignItems: "center", flexWrap: "wrap", columnGap: 3, rowGap: 0.75, px: 1.5, py: 1, border: 1, borderColor: "divider", borderRadius: 1.5, bgcolor: "background.default" }}>
                        <Typography variant="body2" color="text.secondary">Situação comercial</Typography>
                        <Chip size="small" color={corStatus(detalhe.status)} label={rotulosStatus[detalhe.status]} />
                        <Typography variant="body2" color="text.secondary"><strong>Data:</strong> {dataHoraVenda(detalhe.dataHora)}</Typography>
                        <Typography variant="body2" color="text.secondary"><strong>Cliente:</strong> {selecionada?.nomeCliente || detalhe.contasReceber?.[0]?.cliente?.nome
                            || (detalhe.clienteId ? `Cliente #${detalhe.clienteId}` : "Consumidor final")}</Typography>
                        <Typography variant="body2" color="text.secondary"><strong>Sessão:</strong> {detalhe.sessaoCaixaId ? `#${detalhe.sessaoCaixaId}` : "—"}</Typography>
                    </Stack>
                    <Box component="section" aria-label="Resumo financeiro da venda" sx={{ p: 1.5, border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                        <Box component="dl" sx={{ m: 0, display: "grid", gap: 1.5,
                            gridTemplateColumns: { xs: "repeat(2, minmax(0, 1fr))", sm: detalhe.contasReceber?.length ? "repeat(3, minmax(0, 1fr))" : "repeat(2, minmax(0, 1fr))" } }}>
                            <Box sx={{ minWidth: 0, gridColumn: { xs: "1 / -1", sm: "auto" } }}>
                                <Typography component="dt" variant="caption" color="text.secondary">Total da venda</Typography>
                                <Typography component="dd" sx={{ m: 0, fontSize: 24, fontWeight: 700, color: "primary.main", fontVariantNumeric: "tabular-nums" }}>{moedaVenda(detalhe.total)}</Typography>
                            </Box>
                            <Box sx={{ minWidth: 0 }}>
                                <Typography component="dt" variant="caption" color="text.secondary">Pagamentos registrados</Typography>
                                <Typography component="dd" sx={{ m: 0, fontWeight: 600, fontVariantNumeric: "tabular-nums" }}>{erroPagamentos ? "Indisponível" : moedaVenda(pagoAgora)}</Typography>
                            </Box>
                            {!!detalhe.contasReceber?.length && <Box sx={{ minWidth: 0 }}>
                                <Typography component="dt" variant="caption" color="text.secondary">A receber</Typography>
                                <Typography component="dd" sx={{ m: 0, fontWeight: 600, color: aReceber > 0 ? "warning.main" : "text.secondary", fontVariantNumeric: "tabular-nums" }}>{moedaVenda(aReceber)}</Typography>
                            </Box>}
                        </Box>
                        {((!!pagamentosRegistrados.length && !erroPagamentos) || !!detalhe.contasReceber?.length) && <Stack direction="row" aria-label="Formas utilizadas" sx={{ gap: 0.75, flexWrap: "wrap", mt: 1.25 }}>
                            {!erroPagamentos && pagamentosRegistrados.map(pagamento => {
                                const pix = pagamento.formaPagamento === "PIX";
                                const pendente = pix && pagamento.confirmadoFinanceiramente === false;
                                const confirmado = pix && pagamento.confirmadoFinanceiramente === true;
                                return <Chip key={pagamento.id} size="small" variant="outlined"
                                    color={pendente ? "warning" : confirmado ? "success" : "default"}
                                    label={`${rotulosPagamento[pagamento.formaPagamento]}${pendente ? " pendente" : confirmado ? (pagamento.modoRecebimentoSnapshot === "SIMPLIFICADO" ? " registrado no PDV" : " confirmado") : ""} · ${moedaVenda(pagamento.valor)}`}
                                    sx={{ maxWidth: "100%", height: "auto", minHeight: 24, "& .MuiChip-label": { whiteSpace: "normal", py: 0.25, overflowWrap: "anywhere" } }} />;
                            })}
                            {!!detalhe.contasReceber?.length && <Chip size="small" variant="outlined" label="A prazo" />}
                        </Stack>}
                        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
                            Registro operacional não é conciliação bancária. Consulte os pagamentos e as contas a prazo abaixo para acompanhar cada efeito financeiro.
                        </Typography>
                    </Box>
                    {detalhe.status === "FATURADA" && <Box sx={{ display: "flex", justifyContent: "flex-end" }}>
                        <Button size="small" variant="outlined" startIcon={<AssignmentReturnRoundedIcon />}
                            onClick={() => setDevolucaoPreparar(detalhe.id)}>Devolver</Button>
                    </Box>}
                    {detalhe.status === "FATURADA" && <HistoricoDevolucoesVenda key={`${detalhe.id}-${atualizacaoDevolucao}`} vendaId={detalhe.id} />}
                    <Stack component="section" aria-labelledby="itens-venda-titulo" spacing={1.25}>
                    <Typography id="itens-venda-titulo" component="h3" variant="h6" sx={{ fontSize: 16, fontWeight: 700 }}>Itens da venda</Typography>
                    <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                    <Table size="small" aria-label="Itens da venda" sx={{ minWidth: 420 }}>
                        <TableHead><TableRow><TableCell>Produto</TableCell><TableCell align="right">Quantidade</TableCell>
                            <TableCell align="right">Unitário</TableCell><TableCell align="right">Subtotal</TableCell></TableRow></TableHead>
                        <TableBody>{detalhe.itens.map(item => <TableRow key={item.id}>
                            <TableCell>{item.nomeProduto}{!!item.componentesConsumidos?.length && <Box component="details" sx={{ mt: 1 }}>
                                <Typography component="summary" variant="body2" sx={{ cursor: "pointer" }}>Componentes consumidos (histórico)</Typography>
                                {item.componentesConsumidos.map(c => <Typography key={c.movimentoId} variant="body2" color="text.secondary">{c.nome} · {c.quantidade} {c.unidade} · custo unitário {moedaVenda(c.custoUnitario)} · movimento #{c.movimentoId}{c.reversaoId ? ` · reversão #${c.reversaoId}` : ""}</Typography>)}
                            </Box>}</TableCell><TableCell align="right">{item.quantidade}</TableCell>
                            <TableCell align="right">{moedaVenda(item.precoUnitario)}</TableCell>
                            <TableCell align="right">{moedaVenda(item.subtotal)}</TableCell>
                        </TableRow>)}</TableBody>
                    </Table>
                    </TableContainer>
                    <Stack direction="row" spacing={3} sx={{ justifyContent: "flex-end", flexWrap: "wrap" }}>
                        <Typography>Subtotal: <strong>{moedaVenda(detalhe.subtotal)}</strong></Typography>
                        <Typography>Desconto: <strong>{moedaVenda(detalhe.desconto)}</strong></Typography>
                        {detalhe.taxaEntrega !== undefined && <Typography>Taxa de entrega: <strong>{moedaVenda(detalhe.taxaEntrega)}</strong></Typography>}
                        {!!detalhe.troco && <Typography>Troco: <strong>{moedaVenda(detalhe.troco)}</strong></Typography>}
                    </Stack>
                    </Stack>
                    {(!!pagamentos.length || !!erroPagamentos) && <Stack component="section" aria-labelledby="pagamentos-venda-titulo" spacing={1.25}>
                    <Typography id="pagamentos-venda-titulo" component="h3" variant="h6" sx={{ fontSize: 16, fontWeight: 700 }}>Pagamentos</Typography>
                    {erroPagamentos && <Alert severity="error">{erroPagamentos}</Alert>}
                    {temCartao && recebiveis?.vendaId === detalhe.id && recebiveis.erro && <Alert severity="warning"
                        action={<Button color="inherit" onClick={() => { setRecebiveis(null); setTentativaRecebiveis(n => n + 1); }}>Tentar novamente</Button>}>
                        Recebimentos de cartão: {recebiveis.erro}
                    </Alert>}
                    {temCartao && <Button component={Link} to={`/financeiro/recebiveis?vendaId=${detalhe.id}`} target="_blank" rel="noopener noreferrer"
                        size="small" endIcon={<OpenInNewRoundedIcon />} sx={{ alignSelf: "flex-start" }}
                        title="Abrir recebimentos desta venda em nova aba; volte a esta aba para retomar a consulta.">Ver recebimentos de cartão desta venda</Button>}
                    {pagamentos.map(pagamento => {
                        const pix = pagamento.formaPagamento === "PIX";
                        const cartao = pagamento.formaPagamento === "CARTAO_DEBITO" || pagamento.formaPagamento === "CARTAO_CREDITO";
                        const recebivel = recebiveis?.items.find(r => r.vendaId === detalhe.id && r.pagamentoId === pagamento.id
                            && r.tipo === (pagamento.formaPagamento === "CARTAO_DEBITO" ? "DEBITO" : "CREDITO"));
                        const cancelado = pagamento.status === "CANCELADO" || detalhe.status === "CANCELADA";
                        return <Stack key={pagamento.id} spacing={0.75} role={cartao ? "group" : undefined}
                            aria-label={cartao ? `${rotulosPagamento[pagamento.formaPagamento]} · ${moedaVenda(pagamento.valor)}` : undefined}
                            sx={{ p: 1.25, border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                            <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "baseline", gap: 1 }}>
                                <Typography sx={{ fontWeight: 600, minWidth: 0, overflowWrap: "anywhere" }}>{rotulosPagamento[pagamento.formaPagamento]} · {pagamento.configuracaoNomeExibicao || "Configuração histórica não informada"}</Typography>
                                <Typography sx={{ fontWeight: 700, flexShrink: 0, fontVariantNumeric: "tabular-nums" }}>{moedaVenda(pagamento.valor)}</Typography>
                            </Stack>
                            {cartao && (recebiveis?.vendaId !== detalhe.id
                                ? <Typography variant="body2" color="text.secondary">Consultando recebimento do cartão…</Typography>
                                : recebiveis.erro ? <Typography variant="body2" color="text.secondary">Situação indisponível</Typography>
                                    : recebivel ? <Box><StatusChip status={recebivel.status} label={rotulosRecebivel[recebivel.status] ?? "Situação indisponível"} /></Box>
                                        : <Typography variant="body2" color="text.secondary">Recebível não localizado</Typography>)}
                            {pagamento.configuracaoContaFinanceiraDestinoNome && <Typography variant="body2" color="text.secondary">Conta de destino: {pagamento.configuracaoContaFinanceiraDestinoNome}</Typography>}
                            {pix && <Box><Chip size="small" variant="outlined" color={cancelado ? "default" : pagamento.confirmadoFinanceiramente ? "success" : "warning"}
                                label={cancelado ? "Pagamento cancelado" : pagamento.confirmadoFinanceiramente ? (pagamento.modoRecebimentoSnapshot === "SIMPLIFICADO" ? "Registrado no PDV" : "Recebimento confirmado") : "Aguardando confirmação"} /></Box>}
                            {pix && pagamento.confirmadoFinanceiramente && <Typography variant="caption" color="text.secondary">
                                Confirmado em {pagamento.dataConfirmacaoFinanceira ? dataHoraVenda(pagamento.dataConfirmacaoFinanceira) : "—"} · Movimento #{pagamento.movimentacaoFinanceiraId}
                            </Typography>}
                            {pix && !cancelado && !pagamento.confirmadoFinanceiramente && podeCancelar && <Button
                                size="small" variant="contained" sx={{ alignSelf: "flex-start" }} disabled={confirmandoPix} onClick={() => { setErroPix(""); setPixParaConfirmar(pagamento); }}>
                                Confirmar recebimento
                            </Button>}
                        </Stack>;
                    })}
                    </Stack>}
                    {!!detalhe.contasReceber?.length && <Stack component="section" aria-labelledby="parcelas-venda-titulo" spacing={1}>
                        <Typography id="parcelas-venda-titulo" component="h3" variant="h6" sx={{ fontSize: 16, fontWeight: 700 }}>Contas a receber · Parcelas a prazo</Typography>
                        {detalhe.contasReceber.map(conta => <Stack key={conta.id} direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { sm: "center" }, flexWrap: "wrap", p: 1.25, border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                            <Typography variant="body2">{conta.numeroParcela}/{conta.totalParcelas} · {formatarData(conta.dataVencimento)} · <strong>{moedaVenda(conta.valorOriginal)}</strong> · Saldo {moedaVenda(conta.saldo)}</Typography>
                            <StatusChip status={conta.status} label={rotulosContaReceber[conta.status]} />
                            <Button component={Link} to={`/financeiro/contas-receber?contaId=${conta.id}`} size="small" target="_blank" rel="noopener noreferrer"
                                endIcon={<OpenInNewRoundedIcon />} title="Abrir parcela em nova aba; volte a esta aba para retomar a consulta.">Ver em Contas a Receber</Button>
                        </Stack>)}
                    </Stack>}
                </Stack>}
            </DialogContent>
            <DialogActions><Button onClick={fecharDetalhe} disabled={carregandoDetalhe || confirmandoPix}>Fechar</Button></DialogActions>
        </Dialog>

        <Dialog open={pixParaConfirmar !== null} fullWidth maxWidth="xs"
            onClose={confirmandoPix ? undefined : () => setPixParaConfirmar(null)} aria-labelledby="confirmar-pix-titulo">
            <DialogTitle id="confirmar-pix-titulo">Confirmar recebimento PIX?</DialogTitle>
            <DialogContent dividers><Stack spacing={2}>
                <Typography>Valor: <strong>{moedaVenda(pixParaConfirmar?.valor ?? 0)}</strong></Typography>
                <Typography>Configuração: {pixParaConfirmar?.configuracaoNomeExibicao || "Não informada"}</Typography>
                <Typography>Esta ação registrará a entrada financeira.</Typography>
                {erroPix && <Alert severity="error">{erroPix}</Alert>}
            </Stack></DialogContent>
            <DialogActions>
                <Button disabled={confirmandoPix} onClick={() => setPixParaConfirmar(null)}>Cancelar</Button>
                <Button variant="contained" disabled={confirmandoPix} onClick={() => void confirmarPix()}
                    startIcon={confirmandoPix ? <CircularProgress size={18} color="inherit" /> : undefined}>
                    {confirmandoPix ? "Confirmando…" : "Confirmar recebimento"}
                </Button>
            </DialogActions>
        </Dialog>
        <Snackbar open={sucessoPix} autoHideDuration={4000} onClose={() => setSucessoPix(false)}>
            <Alert severity="success" onClose={() => setSucessoPix(false)}>Recebimento PIX confirmado com sucesso.</Alert>
        </Snackbar>

        <Snackbar open={sucesso} autoHideDuration={4000} onClose={() => setSucesso(false)}>
            <Alert severity="success" onClose={() => setSucesso(false)}>Venda cancelada com sucesso.</Alert>
        </Snackbar>
        <NovaDevolucaoDialog open={devolucaoPreparar !== null} vendaIdInicial={devolucaoPreparar}
            onClose={() => setDevolucaoPreparar(null)}
            onConfirmed={() => { setDevolucaoPreparar(null); setAtualizacaoDevolucao(n => n + 1); }} />
    </Stack>;
}
