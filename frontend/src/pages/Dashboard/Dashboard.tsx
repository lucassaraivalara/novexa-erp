import AddShoppingCartRoundedIcon from "@mui/icons-material/AddShoppingCartRounded";
import ArrowForwardRoundedIcon from "@mui/icons-material/ArrowForwardRounded";
import CalendarMonthOutlinedIcon from "@mui/icons-material/CalendarMonthOutlined";
import Inventory2OutlinedIcon from "@mui/icons-material/Inventory2Outlined";
import PaymentsOutlinedIcon from "@mui/icons-material/PaymentsOutlined";
import PeopleAltRoundedIcon from "@mui/icons-material/PeopleAltRounded";
import PersonOutlineRoundedIcon from "@mui/icons-material/PersonOutlineRounded";
import PointOfSaleRoundedIcon from "@mui/icons-material/PointOfSaleRounded";
import QrCode2RoundedIcon from "@mui/icons-material/QrCode2Rounded";
import ReceiptLongRoundedIcon from "@mui/icons-material/ReceiptLongRounded";
import RefreshRoundedIcon from "@mui/icons-material/RefreshRounded";
import StorefrontRoundedIcon from "@mui/icons-material/StorefrontRounded";
import WarehouseRoundedIcon from "@mui/icons-material/WarehouseRounded";
import {
    Alert,
    Box,
    Button,
    ButtonBase,
    Divider,
    Paper,
    Skeleton,
    Stack,
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TableRow,
    Typography,
    useTheme,
} from "@mui/material";
import { useCallback, useEffect, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import PageHeader from "../../components/ui/PageHeader";
import { KpiCard, type KpiTone } from "../../components/ui/StatCard";
import StatusChip from "../../components/ui/StatusChip";
import { listarSessoesAbertas } from "../../services/caixaService";
import { buscarResumoDashboard, mensagemDashboard, type DashboardResumo } from "../../services/dashboardService";
import { listarVendasPaginado, type VendaResumo } from "../../services/vendaService";
import { obterTokensSemanticos } from "../../theme/tokens";
import type { SessaoCaixaAberta } from "../../types/caixa";
import { obterSessao } from "../../utils/auth/sessao";
import { dataExtensaBrasilia, horaBrasilia } from "../../utils/dataHora";
import { dataHoraVenda, moedaVenda, rotulosStatus } from "../Vendas/centralVendasUtils";

export default function Dashboard() {
    const theme = useTheme();
    const tokens = obterTokensSemanticos(theme.palette.mode);
    const sessaoUsuario = obterSessao();

    const [resumo, setResumo] = useState<DashboardResumo | null>(null);
    const [ultimasVendas, setUltimasVendas] = useState<VendaResumo[]>([]);
    const [sessoesDetalhadas, setSessoesDetalhadas] = useState<SessaoCaixaAberta[]>([]);
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [erroVendas, setErroVendas] = useState("");

    const carregar = useCallback((signal?: AbortSignal) => {
        return Promise.allSettled([
            buscarResumoDashboard(signal),
            listarVendasPaginado({}, 0, 5, "dataHora,desc", signal),
            listarSessoesAbertas(signal),
        ]).then(([resResumo, resVendas, resSessoes]) => {
            if (signal?.aborted) return;

            if (resResumo.status === "fulfilled") {
                setResumo(resResumo.value);
                setErro("");
            } else {
                setErro(mensagemDashboard(resResumo.reason));
            }

            if (resVendas.status === "fulfilled") {
                setUltimasVendas(resVendas.value.items);
                setErroVendas("");
            } else {
                setErroVendas("Não foi possível carregar as últimas vendas.");
            }

            if (resSessoes.status === "fulfilled") {
                setSessoesDetalhadas(resSessoes.value);
            } else {
                setSessoesDetalhadas([]);
            }

            setCarregando(false);
        });
    }, []);

    function recarregar() {
        setCarregando(true);
        setErro("");
        setErroVendas("");
        void carregar();
    }

    useEffect(() => {
        const controller = new AbortController();
        void carregar(controller.signal);
        return () => controller.abort();
    }, [carregar]);

    const hoje = dataExtensaBrasilia();
    const hora = horaBrasilia();
    const saudacao = hora >= 5 && hora < 12 ? "Bom dia" : hora >= 12 && hora < 18 ? "Boa tarde" : "Boa noite";
    const nomeUsuario = sessaoUsuario?.nomeUsuario ?? "Usuário";

    const mapaOperadorPorSessao = new Map(
        sessoesDetalhadas.map((item) => [item.sessaoId, item.operadorAbertura])
    );

    const sessoesEnriquecidas = (resumo?.sessoesCaixaAbertas ?? []).map((sessao) => {
        const operador = mapaOperadorPorSessao.get(sessao.sessaoId);
        const ehDoUsuarioAtual =
            operador !== undefined && sessaoUsuario?.id !== undefined
                ? operador.id === sessaoUsuario.id
                : null;
        return { ...sessao, operador, ehDoUsuarioAtual };
    });

    const possuiSessaoPropria = sessoesEnriquecidas.some((s) => s.ehDoUsuarioAtual === true);
    const todasDeOutrosOperadores =
        sessoesEnriquecidas.length > 0 &&
        sessoesEnriquecidas.every((s) => s.ehDoUsuarioAtual === false);

    return (
        <Stack spacing={2}>
            <PageHeader
                titulo={`${saudacao}, ${nomeUsuario}`}
                descricao={`Movimento de hoje · ${hoje}`}
                acaoPrincipal={
                    <Button
                        size="small"
                        variant="outlined"
                        onClick={recarregar}
                        disabled={carregando}
                        startIcon={<RefreshRoundedIcon fontSize="small" />}
                    >
                        Atualizar
                    </Button>
                }
            />

            {erro && (
                <Alert
                    severity="error"
                    action={
                        <Button color="inherit" size="small" onClick={recarregar}>
                            Tentar novamente
                        </Button>
                    }
                >
                    {erro}
                </Alert>
            )}

            {carregando && !resumo ? (
                <DashboardSkeleton />
            ) : (
                resumo && (
                    <>
                        {/* Hierarquia clara: Indicador principal de faturamento + 3 contadores operacionais */}
                        <Box
                            sx={{
                                display: "grid",
                                gap: 1.5,
                                alignItems: "stretch",
                                gridTemplateColumns: {
                                    xs: "minmax(0, 1fr)",
                                    lg: "minmax(340px, 1.35fr) minmax(0, 1.65fr)",
                                },
                            }}
                        >
                            <Paper
                                variant="outlined"
                                sx={{
                                    p: { xs: 1.75, md: 2 },
                                    minWidth: 0,
                                    display: "flex",
                                    flexDirection: "column",
                                    justifyContent: "space-between",
                                    gap: 1.5,
                                    bgcolor: theme.palette.mode === "dark" ? "#112826" : tokens.primary.light,
                                    borderColor: theme.palette.mode === "dark" ? "#1F4B45" : "#C4E3DA",
                                    boxShadow: "none",
                                }}
                            >
                                <Stack direction="row" sx={{ alignItems: "flex-start", justifyContent: "space-between", gap: 1.5 }}>
                                    <Box sx={{ minWidth: 0 }}>
                                        <Typography
                                            variant="body2"
                                            sx={{
                                                fontSize: "13px",
                                                fontWeight: 600,
                                                color: theme.palette.mode === "dark" ? tokens.primary.main : tokens.primary.dark,
                                            }}
                                        >
                                            Faturamento hoje
                                        </Typography>
                                        <Typography
                                            sx={{
                                                mt: 0.5,
                                                fontSize: { xs: "26px", sm: "30px" },
                                                fontWeight: 700,
                                                lineHeight: 1.15,
                                                color: "text.primary",
                                                fontVariantNumeric: "tabular-nums",
                                            }}
                                        >
                                            {moedaVenda(resumo.faturamentoHoje)}
                                        </Typography>
                                    </Box>
                                    <Box
                                        aria-hidden="true"
                                        sx={{
                                            display: "grid",
                                            placeItems: "center",
                                            width: 36,
                                            height: 36,
                                            flexShrink: 0,
                                            borderRadius: "8px",
                                            bgcolor: theme.palette.mode === "dark" ? "rgba(77, 208, 181, .16)" : "#FFFFFF",
                                            color: theme.palette.mode === "dark" ? tokens.primary.main : tokens.primary.dark,
                                            border: "1px solid",
                                            borderColor: theme.palette.mode === "dark" ? "rgba(77, 208, 181, .28)" : "#C4E3DA",
                                            "& > svg": { fontSize: 20 },
                                        }}
                                    >
                                        <PaymentsOutlinedIcon />
                                    </Box>
                                </Stack>

                                <Divider sx={{ borderColor: theme.palette.mode === "dark" ? "rgba(77, 208, 181, .18)" : "#C4E3DA" }} />

                                <Stack
                                    direction="row"
                                    divider={
                                        <Divider
                                            orientation="vertical"
                                            flexItem
                                            sx={{ borderColor: theme.palette.mode === "dark" ? "rgba(77, 208, 181, .18)" : "#C4E3DA" }}
                                        />
                                    }
                                    spacing={2}
                                    sx={{ alignItems: "center" }}
                                >
                                    <Box sx={{ minWidth: 0, flex: 1 }}>
                                        <Typography variant="caption" color="text.secondary" sx={{ display: "block", fontWeight: 600 }}>
                                            Vendas hoje
                                        </Typography>
                                        <Typography
                                            sx={{
                                                fontSize: "17px",
                                                fontWeight: 700,
                                                color: "text.primary",
                                                fontVariantNumeric: "tabular-nums",
                                                lineHeight: 1.3,
                                            }}
                                        >
                                            {resumo.quantidadeVendasHoje}
                                        </Typography>
                                    </Box>
                                    <Box sx={{ minWidth: 0, flex: 1 }}>
                                        <Typography variant="caption" color="text.secondary" sx={{ display: "block", fontWeight: 600 }}>
                                            Ticket médio hoje
                                        </Typography>
                                        <Typography
                                            sx={{
                                                fontSize: "17px",
                                                fontWeight: 700,
                                                color: "text.primary",
                                                fontVariantNumeric: "tabular-nums",
                                                lineHeight: 1.3,
                                            }}
                                        >
                                            {moedaVenda(resumo.ticketMedioHoje)}
                                        </Typography>
                                    </Box>
                                </Stack>
                            </Paper>

                            <Box
                                sx={{
                                    display: "grid",
                                    gap: 1.5,
                                    gridTemplateColumns: {
                                        xs: "repeat(2, minmax(0, 1fr))",
                                        sm: "repeat(3, minmax(0, 1fr))",
                                    },
                                }}
                            >
                                <KpiCard
                                    variante="compact"
                                    titulo="Caixas abertos"
                                    valor={resumo.sessoesCaixaAbertas.length}
                                    detalhe={
                                        resumo.sessoesCaixaAbertas.length === 1
                                            ? "Sessão em andamento"
                                            : "Sessões em andamento"
                                    }
                                    icone={<StorefrontRoundedIcon />}
                                    tone={resumo.sessoesCaixaAbertas.length > 0 ? "success" : "neutral"}
                                />
                                <KpiCard
                                    variante="compact"
                                    titulo="Estoque baixo"
                                    valor={resumo.quantidadeProdutosEstoqueBaixo}
                                    detalhe="No mínimo ou abaixo"
                                    icone={<WarehouseRoundedIcon />}
                                    tone={resumo.quantidadeProdutosEstoqueBaixo > 0 ? "warning" : "neutral"}
                                />
                                <Box sx={{ gridColumn: { xs: "span 2", sm: "auto" }, minWidth: 0 }}>
                                    <KpiCard
                                        variante="compact"
                                        titulo="Clientes ativos"
                                        valor={resumo.quantidadeClientesAtivos}
                                        detalhe="Cadastros disponíveis"
                                        icone={<PeopleAltRoundedIcon />}
                                        tone="primary"
                                    />
                                </Box>
                            </Box>
                        </Box>

                        {/* Bloco operacional: Caixa + Ações rápidas */}
                        <Box
                            sx={{
                                display: "grid",
                                gap: 1.5,
                                alignItems: "stretch",
                                gridTemplateColumns: {
                                    xs: "minmax(0, 1fr)",
                                    md: "minmax(0, 1.3fr) minmax(350px, 1fr)",
                                    lg: "minmax(0, 1.75fr) minmax(330px, 1fr)",
                                },
                            }}
                        >
                            <Paper variant="outlined" sx={{ p: { xs: 1.75, md: 2 }, minWidth: 0 }}>
                                <SectionHeading icone={<StorefrontRoundedIcon />} titulo="Caixa operacional">
                                    {resumo.sessoesCaixaAbertas.length === 0 ? (
                                        <StatusChip status="INATIVO" label="Caixa fechado" />
                                    ) : todasDeOutrosOperadores ? (
                                        <StatusChip status="PENDENTE" label="Aberto por outro operador" />
                                    ) : possuiSessaoPropria ? (
                                        <StatusChip status="ATIVO" label="Seu caixa aberto" />
                                    ) : (
                                        <StatusChip status="ATIVO" label="Caixa aberto" />
                                    )}
                                </SectionHeading>

                                {resumo.sessoesCaixaAbertas.length === 0 ? (
                                    <Stack
                                        direction={{ xs: "column", sm: "row" }}
                                        sx={{
                                            minHeight: 108,
                                            alignItems: { xs: "stretch", sm: "center" },
                                            justifyContent: "space-between",
                                            gap: 1.5,
                                            p: 1.75,
                                            borderRadius: 1.5,
                                            bgcolor: tokens.bg.subtle,
                                            border: "1px solid",
                                            borderColor: "divider",
                                        }}
                                    >
                                        <Box>
                                            <Typography sx={{ fontSize: "15px", fontWeight: 700, color: "text.primary" }}>
                                                Nenhum caixa aberto no momento.
                                            </Typography>
                                            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                                                Abra um caixa para iniciar as vendas no balcão.
                                            </Typography>
                                        </Box>
                                        <Button size="small" variant="outlined" component={Link} to="/financeiro/caixas" sx={{ alignSelf: { xs: "flex-start", sm: "center" }, flexShrink: 0 }}>Abrir caixa</Button>
                                    </Stack>
                                ) : (
                                    <>
                                        <Stack
                                            spacing={1}
                                            sx={{
                                                p: 1.5,
                                                borderRadius: 1.5,
                                                bgcolor: todasDeOutrosOperadores ? tokens.warning.light : tokens.success.light,
                                                border: "1px solid",
                                                borderColor: "divider",
                                            }}
                                        >
                                            {sessoesEnriquecidas.map((sessao) => (
                                                <Stack
                                                    key={sessao.sessaoId}
                                                    direction={{ xs: "column", sm: "row" }}
                                                    sx={{
                                                        justifyContent: "space-between",
                                                        alignItems: { xs: "flex-start", sm: "center" },
                                                        gap: 1,
                                                        py: 0.25,
                                                    }}
                                                >
                                                    <Box sx={{ minWidth: 0 }}>
                                                        <Stack direction="row" spacing={1} sx={{ alignItems: "center", flexWrap: "wrap" }}>
                                                            <Typography
                                                                sx={{ fontSize: "14.5px", fontWeight: 700, color: "text.primary" }}
                                                                noWrap
                                                            >
                                                                {sessao.descricaoCaixa}
                                                            </Typography>
                                                            {sessao.ehDoUsuarioAtual === true && (
                                                                <StatusChip status="ATIVO" label="Sua sessão" />
                                                            )}
                                                        </Stack>
                                                        <Stack
                                                            direction="row"
                                                            spacing={1.25}
                                                            sx={{ alignItems: "center", flexWrap: "wrap", mt: 0.25 }}
                                                        >
                                                            {sessao.operador && (
                                                                <Stack
                                                                    direction="row"
                                                                    spacing={0.5}
                                                                    sx={{ alignItems: "center", color: "text.secondary" }}
                                                                >
                                                                    <PersonOutlineRoundedIcon sx={{ fontSize: 14 }} />
                                                                    <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 600 }}>
                                                                        Operador: {sessao.operador.nome}
                                                                    </Typography>
                                                                </Stack>
                                                            )}
                                                            <Typography variant="caption" color="text.secondary">
                                                                Saldo inicial {moedaVenda(sessao.saldoInicial)}
                                                            </Typography>
                                                        </Stack>
                                                    </Box>
                                                    <Box sx={{ textAlign: { xs: "left", sm: "right" }, flexShrink: 0 }}>
                                                        <Typography variant="caption" color="text.secondary" sx={{ display: "block" }}>
                                                            Esperado em dinheiro
                                                        </Typography>
                                                        <Typography
                                                            sx={{
                                                                fontSize: "15px",
                                                                fontWeight: 700,
                                                                color: "text.primary",
                                                                fontVariantNumeric: "tabular-nums",
                                                            }}
                                                        >
                                                            {moedaVenda(sessao.saldoEsperadoDinheiro)}
                                                        </Typography>
                                                    </Box>
                                                </Stack>
                                            ))}
                                        </Stack>

                                        {todasDeOutrosOperadores && (
                                            <Typography variant="caption" color="text.secondary" sx={{ display: "block", mt: 1 }}>
                                                Os caixas abertos acima pertencem a outro operador. Para vender no seu usuário, abra um caixa disponível em Caixas.
                                            </Typography>
                                        )}

                                        <Stack direction="row" sx={{ justifyContent: "flex-end", gap: 1, mt: 1.5, flexWrap: "wrap" }}>
                                            <Button
                                                size="small"
                                                variant={todasDeOutrosOperadores ? "contained" : "outlined"}
                                                component={Link}
                                                to="/financeiro/caixas"
                                            >
                                                {todasDeOutrosOperadores ? "Gerenciar caixas" : "Ver caixa"}
                                            </Button>
                                            <Button
                                                size="small"
                                                variant={todasDeOutrosOperadores ? "outlined" : "contained"}
                                                component={Link}
                                                to="/pdv"
                                                startIcon={<AddShoppingCartRoundedIcon fontSize="small" />}
                                            >Vender</Button>
                                        </Stack>
                                    </>
                                )}
                            </Paper>

                            <Paper variant="outlined" sx={{ p: { xs: 1.75, md: 2 }, minWidth: 0 }}>
                                <SectionHeading icone={<CalendarMonthOutlinedIcon />} titulo="Ações rápidas" />
                                <Box sx={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 1 }}>
                                    <QuickAction
                                        to="/pdv"
                                        titulo="Nova venda"
                                        descricao="Iniciar venda no balcão"
                                        icone={<AddShoppingCartRoundedIcon />}
                                        tone="success"
                                    />
                                    <QuickAction
                                        to="/estoque?aba=entradas"
                                        titulo="Entrada de mercadoria"
                                        descricao="Acessar entradas"
                                        icone={<Inventory2OutlinedIcon />}
                                        tone="info"
                                    />
                                    <QuickAction
                                        to="/vendas"
                                        titulo="Confirmar PIX"
                                        descricao="Acessar vendas e pagamentos"
                                        icone={<QrCode2RoundedIcon />}
                                        tone="warning"
                                    />
                                    <QuickAction
                                        to="/financeiro/contas-pagar"
                                        titulo="Pagar conta"
                                        descricao="Contas a Pagar"
                                        icone={<ReceiptLongRoundedIcon />}
                                        tone="primary"
                                    />
                                </Box>
                            </Paper>
                        </Box>

                        {/* Últimas vendas + Alertas operacionais */}
                        <Box
                            sx={{
                                display: "grid",
                                gap: 1.5,
                                alignItems: "stretch",
                                gridTemplateColumns: {
                                    xs: "minmax(0, 1fr)",
                                    md: "minmax(0, 1.3fr) minmax(350px, 1fr)",
                                    lg: "minmax(0, 1.75fr) minmax(330px, 1fr)",
                                },
                            }}
                        >
                            <Paper variant="outlined" sx={{ overflow: "hidden", minWidth: 0 }}>
                                <Stack
                                    direction="row"
                                    sx={{
                                        alignItems: "center",
                                        justifyContent: "space-between",
                                        px: { xs: 1.75, md: 2 },
                                        pt: 1.75,
                                        pb: 1.25,
                                    }}
                                >
                                    <SectionHeading icone={<PointOfSaleRoundedIcon />} titulo="Últimas vendas" semMargem />
                                    <Button size="small" variant="text" component={Link} to="/vendas" sx={{ minWidth: 0, px: 1 }}>
                                        Ver todas
                                    </Button>
                                </Stack>

                                {erroVendas ? (
                                    <Alert severity="warning" sx={{ mx: 1.75, mb: 1.75 }}>
                                        {erroVendas}
                                    </Alert>
                                ) : ultimasVendas.length === 0 ? (
                                    <Typography color="text.secondary" sx={{ px: 2, pb: 2.25, fontSize: "13.5px" }}>
                                        Nenhuma venda registrada.
                                    </Typography>
                                ) : (
                                    <TableContainer sx={{ overflowX: "hidden" }}>
                                        <Table size="small" aria-label="Últimas vendas" sx={{ tableLayout: "fixed" }}>
                                            <TableHead>
                                                <TableRow>
                                                    <TableCell sx={{ width: { xs: "40%", sm: "13%" }, px: 1.5 }}>Venda</TableCell>
                                                    <TableCell sx={{ display: { xs: "none", sm: "table-cell" }, width: "21%", px: 1.25 }}>
                                                        Data / hora
                                                    </TableCell>
                                                    <TableCell sx={{ display: { xs: "none", sm: "table-cell" }, px: 1.25 }}>
                                                        Cliente
                                                    </TableCell>
                                                    <TableCell align="right" sx={{ width: { xs: "30%", sm: "19%" }, px: 1.25 }}>
                                                        Total
                                                    </TableCell>
                                                    <TableCell sx={{ width: { xs: "30%", sm: "20%" }, px: 1.25 }}>Status</TableCell>
                                                </TableRow>
                                            </TableHead>
                                            <TableBody>
                                                {ultimasVendas.map((venda) => (
                                                    <TableRow key={venda.id} hover>
                                                        <TableCell sx={{ px: 1.5, overflow: "hidden" }}>
                                                            <Typography sx={{ fontSize: "13px", fontWeight: 700, fontVariantNumeric: "tabular-nums" }}>
                                                                #{venda.id}
                                                            </Typography>
                                                            <Typography
                                                                variant="caption"
                                                                color="text.secondary"
                                                                noWrap
                                                                sx={{ display: { xs: "block", sm: "none" }, fontSize: "11px" }}
                                                            >
                                                                {venda.nomeCliente || "Consumidor final"}
                                                            </Typography>
                                                            <Typography
                                                                variant="caption"
                                                                color="text.secondary"
                                                                sx={{ display: { xs: "block", sm: "none" }, fontSize: "10.5px" }}
                                                            >
                                                                {dataHoraVenda(venda.dataHora)}
                                                            </Typography>
                                                        </TableCell>
                                                        <TableCell
                                                            sx={{
                                                                display: { xs: "none", sm: "table-cell" },
                                                                px: 1.25,
                                                                fontSize: "12.5px",
                                                                fontVariantNumeric: "tabular-nums",
                                                            }}
                                                        >
                                                            {dataHoraVenda(venda.dataHora)}
                                                        </TableCell>
                                                        <TableCell
                                                            sx={{
                                                                display: { xs: "none", sm: "table-cell" },
                                                                px: 1.25,
                                                                overflow: "hidden",
                                                                textOverflow: "ellipsis",
                                                                whiteSpace: "nowrap",
                                                                fontSize: "13px",
                                                            }}
                                                        >
                                                            {venda.nomeCliente || "Consumidor final"}
                                                        </TableCell>
                                                        <TableCell
                                                            align="right"
                                                            sx={{
                                                                px: 1.25,
                                                                fontSize: "13px",
                                                                fontWeight: 600,
                                                                fontVariantNumeric: "tabular-nums",
                                                                whiteSpace: "nowrap",
                                                            }}
                                                        >
                                                            {moedaVenda(venda.total)}
                                                        </TableCell>
                                                        <TableCell sx={{ px: 1 }}>
                                                            <StatusChip status={venda.status} label={rotulosStatus[venda.status]} />
                                                        </TableCell>
                                                    </TableRow>
                                                ))}
                                            </TableBody>
                                        </Table>
                                    </TableContainer>
                                )}
                            </Paper>

                            <Paper variant="outlined" sx={{ p: { xs: 1.75, md: 2 }, minWidth: 0 }}>
                                <SectionHeading icone={<WarehouseRoundedIcon />} titulo="Alertas operacionais" />
                                <Stack spacing={1.25}>
                                    {resumo.quantidadeProdutosEstoqueNegativo > 0 && (
                                        <ButtonBase
                                            component={Link}
                                            to="/estoque?situacaoEstoque=negativo"
                                            aria-label={`${resumo.quantidadeProdutosEstoqueNegativo} produtos com estoque negativo. Revisar estoque.`}
                                            sx={{ width: "100%", textAlign: "left", borderRadius: 1.5 }}
                                        >
                                            <Paper
                                                variant="outlined"
                                                sx={{
                                                    display: "flex",
                                                    width: "100%",
                                                    alignItems: "center",
                                                    gap: 1.25,
                                                    p: 1.25,
                                                    bgcolor: tokens.error.light,
                                                    borderColor: "divider",
                                                    boxShadow: "none",
                                                }}
                                            >
                                                <ToneBadge tone="error">
                                                    <WarehouseRoundedIcon />
                                                </ToneBadge>
                                                <Box sx={{ minWidth: 0 }}>
                                                    <Typography sx={{ fontSize: "13px", fontWeight: 700, color: "text.primary" }}>
                                                        {resumo.quantidadeProdutosEstoqueNegativo}{" "}
                                                        {resumo.quantidadeProdutosEstoqueNegativo === 1
                                                            ? "produto com estoque negativo"
                                                            : "produtos com estoque negativo"}
                                                    </Typography>
                                                    <Typography variant="caption" color="text.secondary">
                                                        Saldo abaixo de zero. Regularize com entrada ou ajuste.
                                                    </Typography>
                                                </Box>
                                                <ArrowForwardRoundedIcon
                                                    sx={{ ml: "auto", flexShrink: 0, fontSize: 17, color: "error.main" }}
                                                />
                                            </Paper>
                                        </ButtonBase>
                                    )}

                                    {resumo.quantidadeProdutosEstoqueBaixo > 0 ? (
                                        <ButtonBase
                                            component={Link}
                                            to="/estoque"
                                            aria-label={`${resumo.quantidadeProdutosEstoqueBaixo} produtos abaixo do mínimo. Revisar estoque.`}
                                            sx={{ width: "100%", textAlign: "left", borderRadius: 1.5 }}
                                        >
                                            <Paper
                                                variant="outlined"
                                                sx={{
                                                    display: "flex",
                                                    width: "100%",
                                                    alignItems: "center",
                                                    gap: 1.25,
                                                    p: 1.25,
                                                    bgcolor: tokens.warning.light,
                                                    borderColor: "divider",
                                                    boxShadow: "none",
                                                }}
                                            >
                                                <ToneBadge tone="warning">
                                                    <WarehouseRoundedIcon />
                                                </ToneBadge>
                                                <Box sx={{ minWidth: 0 }}>
                                                    <Typography sx={{ fontSize: "13px", fontWeight: 700, color: "text.primary" }}>
                                                        {resumo.quantidadeProdutosEstoqueBaixo} produtos abaixo do mínimo
                                                    </Typography>
                                                    <Typography variant="caption" color="text.secondary">
                                                        Revise o estoque e evite falta de produtos.
                                                    </Typography>
                                                </Box>
                                                <ArrowForwardRoundedIcon
                                                    sx={{ ml: "auto", flexShrink: 0, fontSize: 17, color: "warning.main" }}
                                                />
                                            </Paper>
                                        </ButtonBase>
                                    ) : (
                                        resumo.quantidadeProdutosEstoqueNegativo === 0 && (
                                            <Typography color="text.secondary" sx={{ py: 1.5, fontSize: "13.5px" }}>
                                                Nenhum alerta operacional no momento.
                                            </Typography>
                                        )
                                    )}
                                </Stack>
                            </Paper>
                        </Box>
                    </>
                )
            )}
        </Stack>
    );
}

function ToneBadge({ tone, children }: { tone: Exclude<KpiTone, "neutral">; children: ReactNode }) {
    const theme = useTheme();
    const palette = theme.palette[tone];
    return (
        <Box
            aria-hidden="true"
            sx={{
                display: "grid",
                width: 32,
                height: 32,
                flexShrink: 0,
                placeItems: "center",
                borderRadius: "6px",
                color: palette.main,
                bgcolor: palette.light,
                "& svg": { fontSize: 18 },
            }}
        >
            {children}
        </Box>
    );
}

function SectionHeading({
    icone,
    titulo,
    children,
    semMargem = false,
}: {
    icone: ReactNode;
    titulo: string;
    children?: ReactNode;
    semMargem?: boolean;
}) {
    return (
        <Stack
            direction="row"
            sx={{ minWidth: 0, alignItems: "center", justifyContent: "space-between", gap: 1, flexWrap: "wrap", mb: semMargem ? 0 : 1.5 }}
        >
            <Stack direction="row" spacing={1} sx={{ minWidth: 0, alignItems: "center" }}>
                <Box aria-hidden="true" sx={{ display: "grid", color: "text.secondary", "& svg": { fontSize: 19 } }}>
                    {icone}
                </Box>
                <Typography component="h2" noWrap sx={{ fontSize: "16px", fontWeight: 600, color: "text.primary" }}>
                    {titulo}
                </Typography>
            </Stack>
            {children}
        </Stack>
    );
}

function QuickAction({
    to,
    titulo,
    descricao,
    icone,
    tone,
}: {
    to: string;
    titulo: string;
    descricao: string;
    icone: ReactNode;
    tone: Exclude<KpiTone, "neutral">;
}) {
    return (
        <ButtonBase
            component={Link}
            to={to}
            aria-label={`${titulo}: ${descricao}`}
            sx={{
                minWidth: 0,
                borderRadius: "8px",
                textAlign: "left",
                "&.Mui-focusVisible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 },
            }}
        >
            <Paper
                variant="outlined"
                sx={{
                    display: "flex",
                    width: "100%",
                    minWidth: 0,
                    minHeight: 64,
                    alignItems: "center",
                    gap: 0.875,
                    p: 1,
                    boxShadow: "none",
                    transition: "background-color 140ms ease, border-color 140ms ease",
                    "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                    "&:hover": { bgcolor: "action.hover", borderColor: "primary.main" },
                }}
            >
                <ToneBadge tone={tone}>{icone}</ToneBadge>
                <Box sx={{ minWidth: 0, flex: 1 }}>
                    <Typography sx={{ fontSize: { xs: "12px", lg: "12.5px" }, lineHeight: 1.25, fontWeight: 600, color: "text.primary" }}>
                        {titulo}
                    </Typography>
                    <Typography
                        variant="caption"
                        color="text.secondary"
                        sx={{ display: { xs: "none", lg: "block" }, fontSize: "11px", lineHeight: 1.2 }}
                    >
                        {descricao}
                    </Typography>
                </Box>
                <ArrowForwardRoundedIcon sx={{ flexShrink: 0, fontSize: 16, color: "text.secondary" }} />
            </Paper>
        </ButtonBase>
    );
}

function DashboardSkeleton() {
    return (
        <Stack spacing={1.5} aria-label="Carregando resumo operacional">
            <Box
                sx={{
                    display: "grid",
                    gap: 1.5,
                    gridTemplateColumns: {
                        xs: "minmax(0, 1fr)",
                        lg: "minmax(340px, 1.35fr) minmax(0, 1.65fr)",
                    },
                }}
            >
                <Skeleton variant="rounded" height={124} />
                <Box
                    sx={{
                        display: "grid",
                        gap: 1.5,
                        gridTemplateColumns: { xs: "repeat(2, minmax(0, 1fr))", sm: "repeat(3, minmax(0, 1fr))" },
                    }}
                >
                    {Array.from({ length: 3 }, (_, index) => (
                        <Skeleton key={index} variant="rounded" height={124} />
                    ))}
                </Box>
            </Box>
            <Box
                sx={{
                    display: "grid",
                    gap: 1.5,
                    gridTemplateColumns: { xs: "1fr", md: "minmax(0, 1.85fr) minmax(280px, 1fr)" },
                }}
            >
                <Skeleton variant="rounded" height={196} />
                <Skeleton variant="rounded" height={196} />
            </Box>
            <Box
                sx={{
                    display: "grid",
                    gap: 1.5,
                    gridTemplateColumns: { xs: "1fr", md: "minmax(0, 1.85fr) minmax(280px, 1fr)" },
                }}
            >
                <Skeleton variant="rounded" height={240} />
                <Skeleton variant="rounded" height={240} />
            </Box>
        </Stack>
    );
}
