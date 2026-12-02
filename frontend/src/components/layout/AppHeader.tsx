import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import ChevronRightRoundedIcon from "@mui/icons-material/ChevronRightRounded";
import DarkModeRoundedIcon from "@mui/icons-material/DarkModeRounded";
import LightModeRoundedIcon from "@mui/icons-material/LightModeRounded";
import LogoutRoundedIcon from "@mui/icons-material/LogoutRounded";
import MenuRoundedIcon from "@mui/icons-material/MenuRounded";
import SettingsBrightnessRoundedIcon from "@mui/icons-material/SettingsBrightnessRounded";
import {
    AppBar,
    Avatar,
    Box,
    Divider,
    IconButton,
    Stack,
    ToggleButton,
    ToggleButtonGroup,
    Toolbar,
    Tooltip,
    Typography,
    useTheme,
} from "@mui/material";
import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ehRotaConfiguracao, obterBreadcrumbDaPagina } from "../../routes/navigation";
import { listarSessoesAbertas } from "../../services/caixaService";
import { useThemeMode, type ThemeChoice } from "../../theme/ThemeModeContext";
import { obterTokensSemanticos } from "../../theme/tokens";
import type { SessaoCaixaAberta } from "../../types/caixa";
import { obterSessao, removerSessao } from "../../utils/auth/sessao";
import { layoutTokens } from "./layoutTokens";

interface AppHeaderProps {
    aoAbrirMenuMobile?: () => void;
}

const opcoesTema: { value: ThemeChoice; ariaLabel: string; tooltip: string; icone: typeof LightModeRoundedIcon }[] = [
    { value: "light", ariaLabel: "Tema claro", tooltip: "Tema claro", icone: LightModeRoundedIcon },
    { value: "dark", ariaLabel: "Tema escuro", tooltip: "Tema escuro", icone: DarkModeRoundedIcon },
    { value: "auto", ariaLabel: "Tema automático", tooltip: "Tema automático (sistema)", icone: SettingsBrightnessRoundedIcon },
];

type EstadoCaixaHeader =
    | { tipo: "indisponivel" }
    | { tipo: "fechado" }
    | { tipo: "proprio"; sessao: SessaoCaixaAberta }
    | { tipo: "outros"; sessoes: SessaoCaixaAberta[] };

function AppHeader({ aoAbrirMenuMobile }: AppHeaderProps) {
    const location = useLocation();
    const navigate = useNavigate();
    const theme = useTheme();
    const tokens = obterTokensSemanticos(theme.palette.mode);
    const { choice, setChoice } = useThemeMode();

    const sessao = obterSessao();
    const usuarioId = sessao?.id;
    const tokenPresente = Boolean(sessao?.token);
    const [logomarcaComErro, setLogomarcaComErro] = useState(false);
    const [estadoCaixa, setEstadoCaixa] = useState<EstadoCaixaHeader>({ tipo: "indisponivel" });

    useEffect(() => {
        if (!tokenPresente) return;
        const controller = new AbortController();

        const atualizarSessoes = () => {
            listarSessoesAbertas(controller.signal)
                .then((abertas) => {
                    if (controller.signal.aborted) return;
                    if (!Array.isArray(abertas)) {
                        setEstadoCaixa({ tipo: "indisponivel" });
                        return;
                    }
                    const minha =
                        usuarioId !== undefined
                            ? abertas.find((s) => s.operadorAbertura?.id === usuarioId)
                            : undefined;
                    if (minha) {
                        setEstadoCaixa({ tipo: "proprio", sessao: minha });
                    } else if (abertas.length > 0) {
                        setEstadoCaixa({ tipo: "outros", sessoes: abertas });
                    } else {
                        setEstadoCaixa({ tipo: "fechado" });
                    }
                })
                .catch(() => {
                    if (!controller.signal.aborted) {
                        setEstadoCaixa({ tipo: "indisponivel" });
                    }
                });
        };

        atualizarSessoes();
        window.addEventListener("novexa:caixa-atualizado", atualizarSessoes);
        return () => {
            controller.abort();
            window.removeEventListener("novexa:caixa-atualizado", atualizarSessoes);
        };
    }, [location.pathname, tokenPresente, usuarioId]);

    const nomeUsuario = sessao?.nomeUsuario ?? "Usuário";
    const nomeEmpresa =
        sessao?.empresa?.nomeFantasia?.trim() || sessao?.empresa?.razaoSocial?.trim() || "Empresa";
    const logomarcaEmpresa = sessao?.empresa?.logomarca;
    const mostrarLogomarca = Boolean(logomarcaEmpresa) && !logomarcaComErro;

    const iniciais = nomeUsuario
        .split(" ")
        .filter(Boolean)
        .map((parte) => parte.charAt(0).toUpperCase())
        .slice(0, 2)
        .join("");

    const breadcrumb = obterBreadcrumbDaPagina(location.pathname, location.search);

    function handleSair() {
        removerSessao();
        navigate("/login", { replace: true });
    }

    const caixaPill = (() => {
        if (estadoCaixa.tipo === "proprio") {
            return {
                label: `Caixa #${estadoCaixa.sessao.caixaId}`,
                tooltip: `Seu caixa aberto: ${estadoCaixa.sessao.descricaoCaixa}`,
                dotColor: theme.palette.success.main,
                bgcolor: tokens.success.light,
                color: theme.palette.mode === "dark" ? tokens.success.main : tokens.success.dark,
            };
        }
        if (estadoCaixa.tipo === "outros") {
            const resumoOperadores = estadoCaixa.sessoes
                .map((s) => `${s.descricaoCaixa} (${s.operadorAbertura?.nome ?? "Outro operador"})`)
                .join(", ");
            return {
                label: "Caixa ocupado",
                tooltip: `Aberto por outro operador: ${resumoOperadores}. Clique para gerenciar caixas.`,
                dotColor: theme.palette.warning.main,
                bgcolor: tokens.warning.light,
                color: theme.palette.mode === "dark" ? tokens.warning.main : tokens.warning.dark,
            };
        }
        if (estadoCaixa.tipo === "fechado") {
            return {
                label: "Caixa fechado",
                tooltip: "Nenhum caixa aberto no momento. Clique para abrir.",
                dotColor: theme.palette.text.disabled,
                bgcolor: tokens.bg.subtle,
                color: theme.palette.text.secondary,
            };
        }
        return null;
    })();

    const alternarTemaMobile = () => {
        setChoice(theme.palette.mode === "dark" ? "light" : "dark");
    };

    return (
        <AppBar
            position="sticky"
            elevation={0}
            color="transparent"
            sx={{
                top: 0,
                zIndex: theme.zIndex.appBar,
                borderBottom: "1px solid",
                borderColor: "divider",
                borderRadius: 0,
                boxShadow: "none",
                backgroundColor: tokens.bg.header,
            }}
        >
            <Toolbar
                sx={{
                    minHeight: `${layoutTokens.header.altura}px !important`,
                    gap: { xs: 0.75, sm: 1.25 },
                    px: layoutTokens.header.paddingX,
                }}
            >
                {/* Botão menu mobile (< 600px) */}
                {aoAbrirMenuMobile && (
                    <IconButton
                        aria-label="Abrir menu"
                        onClick={aoAbrirMenuMobile}
                        size="small"
                        sx={{
                            display: { xs: "inline-flex", sm: "none" },
                            color: "text.primary",
                            ml: -0.5,
                        }}
                    >
                        <MenuRoundedIcon />
                    </IconButton>
                )}

                {/* Retorno em subpáginas de configurações */}
                {ehRotaConfiguracao(location.pathname) && location.pathname !== "/configuracoes" && (
                    <Tooltip title="Voltar às configurações">
                        <IconButton
                            component={Link}
                            to="/configuracoes"
                            aria-label="Voltar às configurações"
                            size="small"
                            sx={{ color: "text.secondary" }}
                        >
                            <ArrowBackRoundedIcon fontSize="small" />
                        </IconButton>
                    </Tooltip>
                )}

                {/* Breadcrumb semântico (sem h1, preservando h1 único no PageHeader/Dashboard) */}
                <Box
                    component="nav"
                    aria-label="Navegação estrutural"
                    sx={{ flexGrow: 1, minWidth: 0, display: "flex", alignItems: "center" }}
                >
                    <Stack direction="row" spacing={0.5} sx={{ alignItems: "center", minWidth: 0 }}>
                        {breadcrumb.grupo && (
                            <>
                                {breadcrumb.grupoDestino ? (
                                    <Typography
                                        component={Link}
                                        to={breadcrumb.grupoDestino}
                                        noWrap
                                        sx={{
                                            display: { xs: "none", sm: "inline" },
                                            fontSize: "13px",
                                            fontWeight: 500,
                                            color: "text.secondary",
                                            textDecoration: "none",
                                            "&:hover": { color: "text.primary", textDecoration: "underline" },
                                        }}
                                    >
                                        {breadcrumb.grupo}
                                    </Typography>
                                ) : (
                                    <Typography
                                        noWrap
                                        sx={{
                                            display: { xs: "none", sm: "inline" },
                                            fontSize: "13px",
                                            fontWeight: 500,
                                            color: "text.secondary",
                                        }}
                                    >
                                        {breadcrumb.grupo}
                                    </Typography>
                                )}
                                <ChevronRightRoundedIcon
                                    aria-hidden="true"
                                    sx={{
                                        display: { xs: "none", sm: "inline-flex" },
                                        fontSize: 16,
                                        color: "text.disabled",
                                        flexShrink: 0,
                                    }}
                                />
                            </>
                        )}
                        <Typography
                            noWrap
                            sx={{
                                fontSize: "14px",
                                fontWeight: 600,
                                color: "text.primary",
                                minWidth: 0,
                            }}
                        >
                            {breadcrumb.pagina}
                        </Typography>
                    </Stack>
                </Box>

                {/* Status do caixa + empresa/usuário + troca de tema 1-clique + sair */}
                <Box
                    sx={{
                        display: "flex",
                        alignItems: "center",
                        gap: { xs: 0.5, sm: 1 },
                        flexShrink: 0,
                    }}
                >
                    {caixaPill && (
                        <Tooltip title={caixaPill.tooltip}>
                            <Box
                                component={Link}
                                to="/financeiro/caixas"
                                aria-label={caixaPill.tooltip}
                                sx={{
                                    display: { xs: "none", sm: "inline-flex" },
                                    alignItems: "center",
                                    gap: 0.75,
                                    px: 1.125,
                                    height: 28,
                                    borderRadius: "999px",
                                    bgcolor: caixaPill.bgcolor,
                                    color: caixaPill.color,
                                    border: "1px solid",
                                    borderColor: "divider",
                                    fontSize: "12px",
                                    fontWeight: 600,
                                    fontVariantNumeric: "tabular-nums",
                                    textDecoration: "none",
                                    whiteSpace: "nowrap",
                                    transition: "filter 140ms ease, border-color 140ms ease",
                                    "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                                    "&:hover": { borderColor: "primary.main" },
                                }}
                            >
                                <Box
                                    component="span"
                                    aria-hidden="true"
                                    sx={{
                                        width: 7,
                                        height: 7,
                                        borderRadius: "50%",
                                        bgcolor: caixaPill.dotColor,
                                        flexShrink: 0,
                                    }}
                                />
                                <span>{caixaPill.label}</span>
                            </Box>
                        </Tooltip>
                    )}

                    <Box
                        sx={{
                            display: { xs: "none", md: "flex" },
                            alignItems: "center",
                            gap: 1,
                            maxWidth: 260,
                            minWidth: 0,
                        }}
                    >
                        {mostrarLogomarca && logomarcaEmpresa && (
                            <Box
                                component="img"
                                src={logomarcaEmpresa}
                                alt={nomeEmpresa}
                                width={28}
                                height={28}
                                onError={() => setLogomarcaComErro(true)}
                                sx={{
                                    height: 28,
                                    width: 28,
                                    flexShrink: 0,
                                    borderRadius: "4px",
                                    objectFit: "contain",
                                    display: "block",
                                }}
                            />
                        )}
                        <Box sx={{ minWidth: 0, maxWidth: 210, textAlign: "right" }}>
                            <TextoTruncado texto={nomeEmpresa} secundario />
                            <TextoTruncado texto={nomeUsuario} />
                        </Box>
                    </Box>

                    <Avatar
                        sx={{
                            width: 30,
                            height: 30,
                            fontSize: "11.5px",
                            fontWeight: 700,
                            color: theme.palette.mode === "dark" ? tokens.primary.main : tokens.primary.dark,
                            backgroundColor: tokens.primary.light,
                            border: "1px solid",
                            borderColor: "divider",
                        }}
                    >
                        {iniciais}
                    </Avatar>

                    <Divider
                        orientation="vertical"
                        flexItem
                        sx={{ display: { xs: "none", sm: "block" }, height: 22, my: "auto" }}
                    />

                    {/* Troca de tema em 1 clique no desktop/tablet (Claro / Escuro / Auto) */}
                    <ToggleButtonGroup
                        exclusive
                        size="small"
                        value={choice}
                        onChange={(_, value: ThemeChoice | null) => value && setChoice(value)}
                        aria-label="Seleção de tema"
                        sx={{
                            display: { xs: "none", sm: "inline-flex" },
                            bgcolor: tokens.bg.subtle,
                            p: "2px",
                            borderRadius: `${layoutTokens.radius.button}px`,
                            border: "1px solid",
                            borderColor: "divider",
                            "& .MuiToggleButton-root": {
                                border: 0,
                                borderRadius: "4px !important",
                                width: 28,
                                height: 26,
                                p: 0,
                                color: "text.secondary",
                                "&.Mui-selected": {
                                    bgcolor: "background.paper",
                                    color: "primary.main",
                                },
                            },
                        }}
                    >
                        {opcoesTema.map(({ value, ariaLabel, tooltip, icone: Icone }) => (
                            <ToggleButton key={value} value={value} aria-label={ariaLabel}>
                                <Tooltip title={tooltip}>
                                    <Box sx={{ display: "grid", placeItems: "center", width: "100%", height: "100%" }}>
                                        <Icone sx={{ fontSize: 16 }} />
                                    </Box>
                                </Tooltip>
                            </ToggleButton>
                        ))}
                    </ToggleButtonGroup>

                    {/* Troca direta de tema em 1 clique no mobile */}
                    <Tooltip title={theme.palette.mode === "dark" ? "Mudar para tema claro" : "Mudar para tema escuro"}>
                        <IconButton
                            aria-label={theme.palette.mode === "dark" ? "Tema claro" : "Tema escuro"}
                            onClick={alternarTemaMobile}
                            size="small"
                            sx={{ display: { xs: "inline-flex", sm: "none" }, color: "text.secondary" }}
                        >
                            {theme.palette.mode === "dark" ? (
                                <LightModeRoundedIcon fontSize="small" />
                            ) : (
                                <DarkModeRoundedIcon fontSize="small" />
                            )}
                        </IconButton>
                    </Tooltip>

                    <Tooltip title="Sair">
                        <IconButton
                            aria-label="Sair"
                            onClick={handleSair}
                            size="small"
                            sx={{ color: "text.secondary", "&:hover": { color: "text.primary" } }}
                        >
                            <LogoutRoundedIcon fontSize="small" />
                        </IconButton>
                    </Tooltip>
                </Box>
            </Toolbar>
        </AppBar>
    );
}

function TextoTruncado({ texto, secundario = false }: { texto: string; secundario?: boolean }) {
    const [truncado, setTruncado] = useState(false);
    return (
        <Tooltip title={truncado ? texto : ""}>
            <Typography
                noWrap
                variant="body2"
                onMouseEnter={(evento) =>
                    setTruncado(evento.currentTarget.scrollWidth > evento.currentTarget.clientWidth)
                }
                onFocus={(evento) =>
                    setTruncado(evento.currentTarget.scrollWidth > evento.currentTarget.clientWidth)
                }
                sx={{
                    overflow: "hidden",
                    textOverflow: "ellipsis",
                    whiteSpace: "nowrap",
                    fontSize: secundario ? "11.5px" : "12.5px",
                    lineHeight: 1.25,
                    fontWeight: secundario ? 400 : 600,
                    color: secundario ? "text.secondary" : "text.primary",
                }}
            >
                {texto}
            </Typography>
        </Tooltip>
    );
}

export default AppHeader;
