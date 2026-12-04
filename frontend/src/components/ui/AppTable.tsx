import {
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TablePagination,
    TableRow,
    TableSortLabel,
    Typography,
    ButtonBase,
    Toolbar,
    Tooltip,
    CircularProgress,
    Paper,
    InputAdornment,
    IconButton,
    TextField,
    Stack,
    Box,
    Alert,
    Button,
    Checkbox,
    Skeleton,
    useMediaQuery,
    useTheme,
} from "@mui/material";
import ArrowUpwardRoundedIcon from "@mui/icons-material/ArrowUpwardRounded";
import ArrowDownwardRoundedIcon from "@mui/icons-material/ArrowDownwardRounded";
import SwapVertRoundedIcon from "@mui/icons-material/SwapVertRounded";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { Fragment, useLayoutEffect, useMemo, useRef, useState, type KeyboardEvent, type ReactNode } from "react";
import { layoutTokens } from "../layout/layoutTokens";
import { visualTokens } from "../../theme/theme";
import { darkTokens } from "../../theme/darkTokens";
import EmptyState from "./EmptyState";
import LoadingState from "./LoadingState";

const LIMIAR_TABELA_NO_PAINEL = 0.9;
import type { SxProps } from "@mui/system";

export interface Coluna<T> {
    campo: keyof T | string;
    cabecalho: string;
    conteudoCabecalho?: ReactNode;
    largura?: string | number;
    alinhar?: "left" | "center" | "right" | "inherit" | "justify";
    ordenavel?: boolean;
    pesquisavel?: boolean;
    render?: (valor: unknown, linha: T, indice: number) => ReactNode;
    /** Ordem de leitura no cartão móvel; todas as colunas continuam presentes. */
    prioridade?: number;
    /** Mantém esta coluna visível ao rolar horizontalmente. */
    fixaDireita?: boolean;
}

export interface AcaoTabela<T> {
    rotulo: string;
    icone?: ReactNode;
    onClick: (linha: T) => void;
    desabilitado?: (linha: T) => boolean;
    cor?: "primary" | "secondary" | "error" | "inherit";
    tooltip?: string;
}

interface AppTableProps<T> {
    colunas: Coluna<T>[];
    linhas: T[];
    carregando?: boolean;
    vazio?: {
        titulo: string;
        descricao?: string;
        icone?: ReactNode;
        acao?: ReactNode;
    };
    acoes?: AcaoTabela<T>[];
    /** @deprecated Renderize a busca na Page com PageFilters. Mantido durante a migração das telas existentes. */
    busca?: {
        placeholder: string;
        onChange: (valor: string) => void;
        valor: string;
        carregando?: boolean;
        onKeyDown?: (evento: KeyboardEvent<HTMLInputElement>) => void;
    };
    /** @deprecated Renderize filtros de domínio na Page com PageFilters. Mantido durante a migração das telas existentes. */
    filtros?: ReactNode;
    paginacao?: {
        pagina: number;
        linhasPorPagina: number;
        total: number;
        onPageChange: (pagina: number) => void;
        onRowsPerPageChange: (linhas: number) => void;
        opcoesLinhasPorPagina?: number[];
    };
    contagem?: {
        total: number;
        inicio?: number;
        fim?: number;
    };
    ordenacao?: {
        campo: string;
        direcao: "asc" | "desc";
        onSort: (campo: string) => void;
    };
    buscaPorColuna?: {
        campo: string | null;
        onSelecionar: (campo: string) => void;
    };
    ordenacaoComIcone?: boolean;
    ordenacaoRemota?: boolean;
    linhaCliqueavel?: boolean;
    onLinhaClick?: (linha: T) => void;
    obterChaveLinha: (linha: T) => string | number;
    /** Conteúdo opcional sob uma linha, controlado pela página. */
    detalheLinha?: (linha: T) => ReactNode;
    sx?: SxProps;
    minWidth?: number | string;
    compacta?: boolean;
    /** Altura minima reservada em desktop, sem limitar a rolagem da pagina. */
    alturaCorpo?: number | string;
    /** Fixa a coluna de ações (incluindo uma última coluna com campo "acoes"). */
    stickyActions?: boolean;
    obterAriaLabel?: (linha: T) => string;
    /** Cartões responsivos optativos para mobile ou painéis mais estreitos que minWidth. */
    mobileCards?: boolean;
    renderMobileCard?: (linha: T, indice: number) => ReactNode;
    selecao?: {
        selecionadas: readonly (string | number)[];
        onAlterar: (linha: T, selecionada: boolean) => void;
        onAlterarPagina?: (linhas: T[], selecionadas: boolean) => void;
    };
    erro?: { mensagem: string; onTentarNovamente?: () => void };
}

export default function AppTable<T extends Record<string, unknown>>({
    colunas,
    linhas,
    carregando = false,
    vazio,
    acoes,
    busca,
    filtros,
    paginacao,
    contagem,
    ordenacao,
    buscaPorColuna,
    ordenacaoComIcone = false,
    ordenacaoRemota = false,
    linhaCliqueavel = false,
    onLinhaClick,
    obterChaveLinha,
    detalheLinha,
    sx,
    minWidth = 1000,
    compacta = false,
    alturaCorpo,
    stickyActions = false,
    obterAriaLabel,
    mobileCards = false,
    renderMobileCard,
    selecao,
    erro,
}: AppTableProps<T>) {
    const theme = useTheme();
    const mobile = useMediaQuery(theme.breakpoints.down("sm"));
    const painelRef = useRef<HTMLDivElement>(null);
    const [larguraPainel, setLarguraPainel] = useState(0);
    const [ordemLocal, setOrdemLocal] = useState<{ campo: string; direcao: "asc" | "desc" } | null>(null);

    const ordenacaoAtiva = ordenacao ?? ordemLocal;
    const controlesCabecalhoSeparados = Boolean(buscaPorColuna || ordenacaoComIcone);
    const usarCardsMoveis = mobileCards || Boolean(renderMobileCard);
    useLayoutEffect(() => {
        const painel = painelRef.current;
        if (!usarCardsMoveis || typeof minWidth !== "number" || !painel || typeof ResizeObserver === "undefined") return;
        const atualizarLargura = () => {
            const largura = painel.clientWidth;
            setLarguraPainel(atual => atual === largura ? atual : largura);
        };
        atualizarLargura();
        const observador = new ResizeObserver(atualizarLargura);
        observador.observe(painel);
        return () => observador.disconnect();
    }, [usarCardsMoveis, minWidth]);
    const cabemCartoesEmPainel = typeof minWidth === "number" && larguraPainel > 0
        && larguraPainel < minWidth * LIMIAR_TABELA_NO_PAINEL;
    const mostrarCartoesMoveis = usarCardsMoveis && (mobile || cabemCartoesEmPainel);
    const chavesSelecionadas = new Set(selecao?.selecionadas.map(String) ?? []);
    const todasPaginaSelecionadas = linhas.length > 0 && linhas.every(linha => chavesSelecionadas.has(String(obterChaveLinha(linha))));
    const algumaPaginaSelecionada = linhas.some(linha => chavesSelecionadas.has(String(obterChaveLinha(linha))));
    const colunasCartao = useMemo(() => [...colunas].sort((a, b) => (a.prioridade ?? 100) - (b.prioridade ?? 100)), [colunas]);

    const linhasOrdenadas = useMemo(() => {
        if (ordenacaoRemota || !ordenacaoAtiva) return linhas;
        const { campo, direcao } = ordenacaoAtiva;
        return [...linhas].sort((a, b) => {
            const va = a[campo] as string | number | boolean | null | undefined;
            const vb = b[campo] as string | number | boolean | null | undefined;
            if (va === vb) return 0;
            if (va === null || va === undefined) return 1;
            if (vb === null || vb === undefined) return -1;
            const cmp = va > vb ? 1 : -1;
            return direcao === "asc" ? cmp : -cmp;
        });
    }, [linhas, ordenacaoAtiva, ordenacaoRemota]);

    const contagemExibida = useMemo(() => {
        const total = paginacao?.total ?? contagem?.total;
        if (total === undefined) return null;
        if (total === 0) return { inicio: 0, fim: 0, total };
        if (paginacao) {
            const inicio = paginacao.pagina * paginacao.linhasPorPagina + 1;
            return { inicio, fim: Math.min(inicio + paginacao.linhasPorPagina - 1, total), total };
        }
        return {
            inicio: contagem?.inicio ?? (linhasOrdenadas.length ? 1 : 0),
            fim: contagem?.fim ?? Math.min(linhasOrdenadas.length, total),
            total,
        };
    }, [contagem, linhasOrdenadas.length, paginacao]);

    function handleOrdenar(campo: string) {
        if (ordenacao) {
            ordenacao.onSort(campo);
        } else {
            setOrdemLocal((prev) => ({
                campo,
                direcao: prev?.campo === campo && prev.direcao === "asc" ? "desc" : "asc",
            }));
        }
    }

    return (
        <Paper ref={painelRef} data-app-table variant="outlined" sx={{ minWidth: 0, maxWidth: "100%", overflow: "hidden", bgcolor: "background.paper", borderRadius: `${visualTokens.radius.surface}px`, boxShadow: visualTokens.shadow.surface, ...sx }}>
            {erro?.mensagem && !carregando && <Alert severity="error" sx={{ m: 1.5 }}
                action={erro.onTentarNovamente ? <Button color="inherit" onClick={erro.onTentarNovamente}>Tentar novamente</Button> : undefined}>
                {erro.mensagem}
            </Alert>}
            {/* Compatibilidade temporária para páginas ainda não migradas para PageFilters. */}
            {(busca || filtros) && (
                <Toolbar
                    sx={{
                        px: { xs: 2, md: 3 },
                        py: 1.5,
                        borderBottom: "1px solid",
                        borderColor: "divider",
                        backgroundColor: "background.paper",
                    }}
                >
                    <Stack
                        sx={{
                            flexDirection: { xs: "column", sm: "row" },
                            gap: 2,
                            flexWrap: "wrap",
                            width: "100%",
                        }}
                    >
                        {busca && (
                            <TextField
                                fullWidth
                                size="small"
                                aria-label={`Pesquisar: ${busca.placeholder}`}
                                placeholder={busca.placeholder}
                                value={busca.valor}
                                onChange={(e) => busca.onChange(e.target.value)}
                                onKeyDown={busca.onKeyDown}
                                slotProps={{
                                    input: {
                                        startAdornment: (
                                            <InputAdornment position="start">
                                                <SearchRoundedIcon fontSize="small" color="action" />
                                            </InputAdornment>
                                        ),
                                        endAdornment: busca.carregando ? <CircularProgress size={18} aria-label="Pesquisando…" /> : undefined,
                                    },
                                }}
                                sx={{
                                    flex: 1,
                                    minWidth: { xs: 0, sm: 280 },
                                    "& .MuiOutlinedInput-root": {
                                        borderRadius: `${visualTokens.radius.control}px`,
                                    },
                                }}
                            />
                        )}
                        {filtros}
                    </Stack>
                </Toolbar>
            )}

            {!mostrarCartoesMoveis && <TableContainer
                sx={{
                    minHeight: alturaCorpo ? { md: alturaCorpo } : undefined,
                    maxWidth: "100%",
                    overflowX: "auto",
                    containerType: "inline-size",
                }}
            >
                <Table
                    aria-label="Tabela de resultados"
                    size="medium"
                    sx={{
                        minWidth,
                        tableLayout: "fixed",
                    }}
                >
                    <TableHead>
                        <TableRow>
                            {selecao && <TableCell padding="checkbox" sx={{ backgroundColor: theme => theme.palette.mode === "dark" ? darkTokens.tableHead : layoutTokens.table.headerBg }}>
                                {selecao.onAlterarPagina && <Checkbox slotProps={{ input: { "aria-label": "Selecionar todos os registros da página" } }}
                                    checked={todasPaginaSelecionadas} indeterminate={algumaPaginaSelecionada && !todasPaginaSelecionadas}
                                    disabled={carregando || linhas.length === 0}
                                    onChange={(_, checked) => selecao.onAlterarPagina?.(linhas, checked)} />}
                            </TableCell>}
                            {colunas.map((coluna, indiceColuna) => (
                                <TableCell
                                    key={String(coluna.campo)}
                                    align={coluna.alinhar ?? "left"}
                                    sortDirection={coluna.ordenavel && ordenacaoAtiva?.campo === String(coluna.campo) ? ordenacaoAtiva.direcao : false}
                                    sx={{
                                        width: coluna.largura,
                                        height: 44,
                                        py: 0.75,
                                        fontWeight: 600,
                                        color: "text.secondary",
                                        backgroundColor: theme => theme.palette.mode === "dark" ? darkTokens.tableHead : layoutTokens.table.headerBg,
                                        textTransform: "none",
                                        letterSpacing: 0,
                                        fontSize: "13px",
                                        borderBottom: "1px solid",
                                        borderColor: "divider",
                                        whiteSpace: "nowrap",
                                        overflow: "hidden",
                                        textOverflow: "ellipsis",
                                        ...((coluna.fixaDireita || (stickyActions && !acoes?.length && indiceColuna === colunas.length - 1 && coluna.campo === "acoes"))
                                            ? { position: "sticky", right: 0, zIndex: 2, boxShadow: "-8px 0 12px -12px rgba(0,0,0,.5)" } : {}),
                                    }}
                                >
                                    {controlesCabecalhoSeparados ? (
                                        <Stack direction="row" sx={{ alignItems: "center", justifyContent: coluna.alinhar === "right" ? "flex-end" : "flex-start", gap: 0.5, minWidth: 0 }}>
                                            {buscaPorColuna && coluna.pesquisavel ? (
                                                <ButtonBase
                                                    type="button"
                                                    onClick={() => buscaPorColuna.onSelecionar(String(coluna.campo))}
                                                    aria-label={`Buscar por: ${coluna.cabecalho}`}
                                                    aria-pressed={buscaPorColuna.campo === String(coluna.campo)}
                                                    sx={{
                                                        font: "inherit", textAlign: "inherit", px: 0.5, py: 0.5,
                                                        borderRadius: 1, minWidth: 0,
                                                        color: buscaPorColuna.campo === String(coluna.campo) ? "primary.main" : "inherit",
                                                        bgcolor: buscaPorColuna.campo === String(coluna.campo) ? "action.selected" : "transparent",
                                                        "&.Mui-focusVisible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 },
                                                    }}
                                                >
                                                    {coluna.cabecalho}
                                                </ButtonBase>
                                            ) : coluna.cabecalho}
                                            {coluna.ordenavel && (
                                                <Tooltip title={`Ordenar por ${coluna.cabecalho}: ${ordenacaoAtiva?.campo === String(coluna.campo) && ordenacaoAtiva.direcao === "asc" ? "decrescente" : "crescente"}`}>
                                                    <IconButton
                                                        type="button"
                                                        size="small"
                                                        aria-label={`Ordenar por ${coluna.cabecalho}: ${ordenacaoAtiva?.campo === String(coluna.campo) && ordenacaoAtiva.direcao === "asc" ? "decrescente" : "crescente"}`}
                                                        onClick={() => handleOrdenar(String(coluna.campo))}
                                                        color={ordenacaoAtiva?.campo === String(coluna.campo) ? "primary" : "default"}
                                                        sx={{ width: 32, height: 32, flexShrink: 0, "&.Mui-focusVisible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 } }}
                                                    >
                                                        {ordenacaoAtiva?.campo !== String(coluna.campo) ? <SwapVertRoundedIcon fontSize="small" />
                                                            : ordenacaoAtiva.direcao === "asc" ? <ArrowUpwardRoundedIcon fontSize="small" /> : <ArrowDownwardRoundedIcon fontSize="small" />}
                                                    </IconButton>
                                                </Tooltip>
                                            )}
                                        </Stack>
                                    ) : coluna.ordenavel && ordenacaoAtiva ? (
                                        <TableSortLabel
                                            active={ordenacaoAtiva.campo === String(coluna.campo)}
                                            direction={ordenacaoAtiva.campo === String(coluna.campo) ? ordenacaoAtiva.direcao : "asc"}
                                            onClick={() => handleOrdenar(String(coluna.campo))}
                                        >
                                            {coluna.cabecalho}
                                        </TableSortLabel>
                                    ) : (
                                        coluna.conteudoCabecalho ?? coluna.cabecalho
                                    )}
                                </TableCell>
                            ))}
                            {acoes && acoes.length > 0 && (
                                <TableCell
                                    align="center"
                                    sx={{
                                        height: 44,
                                        py: 0.75,
                                        fontWeight: 600,
                                        color: "text.secondary",
                                        backgroundColor: theme => theme.palette.mode === "dark" ? darkTokens.tableHead : layoutTokens.table.headerBg,
                                        textTransform: "none",
                                        letterSpacing: 0,
                                        fontSize: "13px",
                                        borderBottom: "1px solid",
                                        borderColor: "divider",
                                        whiteSpace: "nowrap",
                                        width: acoes.length * 44 + 16,
                                        ...(stickyActions ? { position: "sticky", right: 0, zIndex: 2, boxShadow: "-8px 0 12px -12px rgba(0,0,0,.5)" } : {}),
                                    }}
                                >
                                    Ações
                                </TableCell>
                            )}
                        </TableRow>
                    </TableHead>
                    <TableBody>
                        {carregando ? (
                            <Fragment>
                            <TableRow>
                                <TableCell colSpan={colunas.length + (acoes && acoes.length > 0 ? 1 : 0) + (selecao ? 1 : 0)} align="center">
                                    <Box sx={{ width: "calc(100cqw - 32px)", position: "sticky", left: 16 }}>
                                        <LoadingState tamanho="pequeno" mensagem="Carregando dados…" />
                                    </Box>
                                </TableCell>
                            </TableRow>
                            {[0, 1, 2, 3, 4].map(indice => <TableRow key={`skeleton-${indice}`} aria-hidden="true">
                                {Array.from({ length: colunas.length + (acoes?.length ? 1 : 0) + (selecao ? 1 : 0) }, (_, coluna) =>
                                    <TableCell key={coluna}><Skeleton variant="text" animation="wave" sx={{ maxWidth: coluna === 0 ? 160 : 100 }} /></TableCell>)}
                            </TableRow>)}
                            </Fragment>
                        ) : linhasOrdenadas.length === 0 ? (
                            <TableRow>
                                <TableCell colSpan={colunas.length + (acoes && acoes.length > 0 ? 1 : 0) + (selecao ? 1 : 0)} align="center">
                                    <Box sx={{ width: "calc(100cqw - 32px)", position: "sticky", left: 16 }}>
                                    {vazio ? (
                                        <EmptyState
                                            titulo={vazio.titulo}
                                            descricao={vazio.descricao}
                                            acao={vazio.acao}
                                            icone={vazio.icone}
                                        />
                                    ) : (
                                        <EmptyState
                                            titulo="Nenhum registro encontrado"
                                            descricao="Tente ajustar os filtros ou cadastre um novo item."
                                        />
                                    )}
                                    </Box>
                                </TableCell>
                            </TableRow>
                        ) : (
                            linhasOrdenadas.map((linha, indice) => {
                                const detalhe = detalheLinha?.(linha);
                                return <Fragment key={obterChaveLinha(linha)}>
                                <TableRow
                                    hover
                                    selected={Boolean(detalhe) || chavesSelecionadas.has(String(obterChaveLinha(linha)))}
                                    aria-label={obterAriaLabel?.(linha)}
                                    sx={{
                                        height: compacta ? 40 : 48,
                                        bgcolor: "background.paper",
                                        cursor: linhaCliqueavel || onLinhaClick ? "pointer" : "default",
                                        "&:hover": {
                                            backgroundColor: "action.hover",
                                        },
                                        "&:focus-visible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: -2 },
                                    }}
                                    onClick={linhaCliqueavel || onLinhaClick ? () => onLinhaClick?.(linha) : undefined}
                                    onKeyDown={linhaCliqueavel || onLinhaClick ? (evento) => {
                                        if (evento.key === "Enter" || evento.key === " ") {
                                            evento.preventDefault();
                                            onLinhaClick?.(linha);
                                        }
                                    } : undefined}
                                    tabIndex={linhaCliqueavel || onLinhaClick ? 0 : undefined}
                                >
                                    {selecao && <TableCell padding="checkbox">
                                        <Checkbox slotProps={{ input: { "aria-label": `Selecionar ${obterAriaLabel?.(linha) ?? `linha ${obterChaveLinha(linha)}`}` } }}
                                            checked={chavesSelecionadas.has(String(obterChaveLinha(linha)))}
                                            onClick={evento => evento.stopPropagation()}
                                            onChange={(_, checked) => selecao.onAlterar(linha, checked)} />
                                    </TableCell>}
                                    {colunas.map((coluna, indiceColuna) => {
                                        const valor = String(coluna.campo).split(".").reduce((obj: unknown, key: string) => (obj as Record<string, unknown>)?.[key], linha as Record<string, unknown>);
                                        return (
                                            <TableCell
                                                key={String(coluna.campo)}
                                                align={coluna.alinhar ?? "left"}
                                                sx={{
                                                    padding: layoutTokens.table.cellPadding,
                                                    ...(compacta ? { padding: layoutTokens.table.cellPaddingCompact } : {}),
                                                    fontSize: layoutTokens.typography.body,
                                                    ...visualTokens.numeric,
                                                    lineHeight: 1.4,
                                                    borderBottom: 1,
                                                    borderColor: "divider",
                                                    whiteSpace: "nowrap",
                                                    overflow: "hidden",
                                                    textOverflow: "ellipsis",
                                                    ...((coluna.fixaDireita || (stickyActions && !acoes?.length && indiceColuna === colunas.length - 1 && coluna.campo === "acoes"))
                                                        ? { position: "sticky", right: 0, zIndex: 1, backgroundColor: "background.paper", boxShadow: "-8px 0 12px -12px rgba(0,0,0,.5)" } : {}),
                                                }}
                                            >
                                                {coluna.render ? coluna.render(valor, linha, indice) : String(valor ?? "—")}
                                            </TableCell>
                                        );
                                    })}
                                    {acoes && acoes.length > 0 && (
                                        <TableCell align="center" sx={{ padding: "4px 8px", whiteSpace: "nowrap",
                                            ...(stickyActions ? { position: "sticky", right: 0, zIndex: 1, backgroundColor: "background.paper", boxShadow: "-8px 0 12px -12px rgba(0,0,0,.5)" } : {}) }}>
                                            <Stack
                                                sx={{
                                                    flexDirection: "row",
                                                    gap: 0.5,
                                                    justifyContent: "center",
                                                }}
                                            >
                                                {acoes.map((acao, idx) => (
                                                    <Tooltip key={idx} title={acao.tooltip ?? acao.rotulo}>
                                                        <span>
                                                            <IconButton
                                                                size="small"
                                                                color={acao.cor ?? "inherit"}
                                                                onClick={(evento) => {
                                                                    evento.stopPropagation();
                                                                    acao.onClick(linha);
                                                                }}
                                                                disabled={acao.desabilitado?.(linha)}
                                                                aria-label={acao.tooltip ?? acao.rotulo}
                                                                sx={{
                                                                    width: { xs: 44, sm: 36 },
                                                                    height: { xs: 44, sm: 36 },
                                                                    borderRadius: `${visualTokens.radius.control}px`,
                                                                    border: "1px solid",
                                                                    borderColor: acao.cor === "error" ? "error.light" : "divider",
                                                                    ...(acao.cor === "error" ? { bgcolor: "error.light" } : {}),
                                                                    ...(!acao.cor || acao.cor === "inherit" ? { color: "text.secondary" } : {}),
                                                                    "&:hover": {
                                                                        backgroundColor: "action.hover",
                                                                        ...(acao.cor === "error" ? { color: "error.main", backgroundColor: "error.light" } : {}),
                                                                    },
                                                                    "&.Mui-focusVisible": {
                                                                        outline: "2px solid",
                                                                        outlineColor: acao.cor === "error" ? "error.main" : "primary.main",
                                                                        outlineOffset: 2,
                                                                    },
                                                                }}
                                                            >
                                                                {acao.icone}
                                                            </IconButton>
                                                        </span>
                                                    </Tooltip>
                                                ))}
                                            </Stack>
                                        </TableCell>
                                    )}
                                </TableRow>
                                {detalhe && <TableRow><TableCell colSpan={colunas.length + (acoes?.length ? 1 : 0) + (selecao ? 1 : 0)} sx={{ p: 0, whiteSpace: "normal" }}>
                                    {detalhe}
                                </TableCell></TableRow>}
                                </Fragment>;
                            })
                        )}
                    </TableBody>
                </Table>
            </TableContainer>}

            {mostrarCartoesMoveis && <Box sx={{ px: 1.5, py: 1 }}>
                {!carregando && linhasOrdenadas.length > 0 && colunas.some(coluna => coluna.ordenavel) && <Stack direction="row" sx={{ gap: 0.5, overflowX: "auto", pb: 1 }}>
                    {colunas.filter(coluna => coluna.ordenavel).map(coluna => <Button key={String(coluna.campo)} size="small"
                        variant={ordenacaoAtiva?.campo === String(coluna.campo) ? "contained" : "outlined"}
                        onClick={() => handleOrdenar(String(coluna.campo))} sx={{ whiteSpace: "nowrap", flexShrink: 0 }}>
                        {coluna.cabecalho}{ordenacaoAtiva?.campo === String(coluna.campo) ? ` ${ordenacaoAtiva.direcao === "asc" ? "↑" : "↓"}` : ""}
                    </Button>)}
                </Stack>}
                {carregando ? <>
                    <LoadingState tamanho="pequeno" mensagem="Carregando dados…" />
                    <Stack aria-hidden="true" sx={{ gap: 1 }}>
                        {[0, 1, 2].map(indice => <Paper key={indice} variant="outlined" sx={{ p: 1.5 }}>
                            <Skeleton variant="text" width="38%" />
                            <Skeleton variant="text" width="72%" />
                            <Skeleton variant="text" width="54%" />
                        </Paper>)}
                    </Stack>
                </> : linhasOrdenadas.length === 0 ? <EmptyState
                    titulo={vazio?.titulo ?? "Nenhum registro encontrado"}
                    descricao={vazio?.descricao}
                    icone={vazio?.icone}
                    acao={vazio?.acao}
                /> : <Stack role="list" aria-label="Resultados em cartões" sx={{ gap: 1 }}>
                    {linhasOrdenadas.map((linha, indice) => <Box role="listitem" key={obterChaveLinha(linha)}
                        aria-label={obterAriaLabel?.(linha)}
                        sx={{ p: 1.5, border: 1, borderColor: "divider", borderRadius: `${visualTokens.radius.control}px`, bgcolor: "background.paper" }}>
                        {selecao && <Checkbox slotProps={{ input: { "aria-label": `Selecionar ${obterAriaLabel?.(linha) ?? `linha ${obterChaveLinha(linha)}`}` } }}
                            checked={chavesSelecionadas.has(String(obterChaveLinha(linha)))}
                            onChange={(_, checked) => selecao.onAlterar(linha, checked)} />}
                        {renderMobileCard ? renderMobileCard(linha, indice) : <Stack sx={{ gap: 0.75 }}>
                            {colunasCartao.map(coluna => {
                                const valor = String(coluna.campo).split(".").reduce((obj: unknown, key: string) => (obj as Record<string, unknown>)?.[key], linha as Record<string, unknown>);
                                return <Stack key={String(coluna.campo)} direction="row" sx={{ justifyContent: "space-between", gap: 1.5, alignItems: "start" }}>
                                    <Typography variant="caption" color="text.secondary" sx={{ flexShrink: 0 }}>{coluna.cabecalho}</Typography>
                                    <Box sx={{ minWidth: 0, textAlign: coluna.alinhar === "right" ? "right" : "left", overflowWrap: "anywhere" }}>
                                        {coluna.render ? coluna.render(valor, linha, indice) : String(valor ?? "—")}
                                    </Box>
                                </Stack>;
                            })}
                        </Stack>}
                        {acoes?.length ? <Stack direction="row" sx={{ gap: 1, flexWrap: "wrap", mt: 1 }}>
                            {acoes.map((acao, indiceAcao) => <Button key={indiceAcao} size="small" color={acao.cor ?? "primary"} startIcon={acao.icone}
                                sx={{ minHeight: { xs: 44, sm: 36 }, px: 1.5 }}
                                aria-label={acao.tooltip ?? acao.rotulo} disabled={acao.desabilitado?.(linha)} onClick={() => acao.onClick(linha)}>
                                {acao.rotulo}
                            </Button>)}
                        </Stack> : null}
                        {onLinhaClick && <Button size="small" onClick={() => onLinhaClick(linha)} sx={{ mt: 1 }}>Ver detalhes</Button>}
                    </Box>)}
                </Stack>}
            </Box>}

            {contagemExibida && (
                <Toolbar
                    component="footer"
                    aria-label="Contagem e paginação da tabela"
                    sx={{
                        px: { xs: 1, md: 2 },
                        py: 1,
                        borderTop: "1px solid",
                        borderColor: "divider",
                        backgroundColor: "background.paper",
                        justifyContent: "space-between",
                        flexWrap: "wrap",
                        gap: 1,
                        flexShrink: 0,
                    }}
                >
                    <Typography variant="body2" color="text.secondary" aria-live="polite" sx={visualTokens.numeric}>
                        {`${contagemExibida.inicio}–${contagemExibida.fim} de ${contagemExibida.total}`}
                    </Typography>
                    {paginacao && <TablePagination
                        component="div"
                        count={paginacao.total}
                        page={paginacao.pagina}
                        rowsPerPage={paginacao.linhasPorPagina}
                        rowsPerPageOptions={paginacao.opcoesLinhasPorPagina ?? [10, 25, 50]}
                        onPageChange={(_, p) => paginacao.onPageChange(p)}
                        onRowsPerPageChange={(e) => paginacao.onRowsPerPageChange(Number(e.target.value))}
                        labelDisplayedRows={() => ""}
                        labelRowsPerPage="Itens por página"
                        getItemAriaLabel={(tipo) => tipo === "next" ? "Próxima página" : "Página anterior"}
                        sx={{
                            minWidth: 0,
                            "& .MuiTablePagination-toolbar": { px: 0, minHeight: 40, flexWrap: "wrap", rowGap: 0.5 },
                            "& .MuiTablePagination-selectLabel": { fontSize: "13px" },
                            "& .MuiTablePagination-select": { ...visualTokens.numeric },
                            "& .MuiTablePagination-actions": { ml: 1 },
                            "& .MuiIconButton-root:focus-visible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 },
                        }}
                    />}
                </Toolbar>
            )}
        </Paper>
    );
}
