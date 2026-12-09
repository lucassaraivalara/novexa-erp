import AddShoppingCartRoundedIcon from "@mui/icons-material/AddShoppingCartRounded";
import ChevronRightRoundedIcon from "@mui/icons-material/ChevronRightRounded";
import CloseRoundedIcon from "@mui/icons-material/CloseRounded";
import DashboardRoundedIcon from "@mui/icons-material/DashboardRounded";
import ExpandLessRoundedIcon from "@mui/icons-material/ExpandLessRounded";
import ExpandMoreRoundedIcon from "@mui/icons-material/ExpandMoreRounded";
import MenuRoundedIcon from "@mui/icons-material/MenuRounded";
import PushPinOutlinedIcon from "@mui/icons-material/PushPinOutlined";
import PushPinRoundedIcon from "@mui/icons-material/PushPinRounded";
import ReceiptLongRoundedIcon from "@mui/icons-material/ReceiptLongRounded";
import {
    BottomNavigation,
    BottomNavigationAction,
    Box,
    Button,
    ClickAwayListener,
    Collapse,
    Divider,
    Drawer,
    IconButton,
    List,
    ListItemButton,
    ListItemIcon,
    ListItemText,
    Paper,
    Popover,
    Stack,
    Switch,
    Tooltip,
    Typography,
    useMediaQuery,
    useTheme,
} from "@mui/material";
import { useCallback, useEffect, useRef, useState, type KeyboardEvent as ReactKeyboardEvent } from "react";
import { Link, useLocation } from "react-router-dom";
import {
    itemMenuAtivo,
    menuPrincipal,
    obterCaminhoDaRota,
    rotaPdv,
    type AreaMenu,
} from "../../routes/navigation";
import { obterTokensSemanticos, visualTokens } from "../../theme/tokens";
import { NovexaBrand, NovexaSymbol } from "../ui/NovexaBrand";
import { layoutTokens } from "./layoutTokens";

const STORAGE_FIXED_KEY = "novexa-menu-fixed";
const STORAGE_HOVER_KEY = "novexa-menu-hover";
const HOVER_INTENT_MS = 240;
const HOVER_LEAVE_MS = 300;

interface SidebarProps {
    mobileAberto?: boolean;
    aoAbrirMobile?: () => void;
    aoFecharMobile?: () => void;
}

export default function Sidebar({
    mobileAberto = false,
    aoAbrirMobile,
    aoFecharMobile,
}: SidebarProps) {
    const location = useLocation();
    const theme = useTheme();
    const dark = theme.palette.mode === "dark";
    const tokens = obterTokensSemanticos(theme.palette.mode);
    const mobile = useMediaQuery(theme.breakpoints.down("sm"));
    const hoverCapable = useMediaQuery("(hover: hover) and (pointer: fine)");

    const [fixado, setFixado] = useState(
        () => localStorage.getItem(STORAGE_FIXED_KEY) !== "false"
    );
    const [hoverHabilitado, setHoverHabilitado] = useState(
        () => localStorage.getItem(STORAGE_HOVER_KEY) !== "false"
    );
    const [hoverExpandido, setHoverExpandido] = useState(false);

    const areasPrincipais = menuPrincipal.filter((area) => !area.rodape);
    const areasRodape = menuPrincipal.filter((area) => area.rodape);

    const grupoAtivoAtual =
        areasPrincipais.find(
            (area) => !area.destinoDireto && itemMenuAtivo(area, location.pathname, location.search)
        )?.id ?? null;

    // Mantém múltiplos grupos expandidos simultaneamente entre navegações.
    const [gruposManuais, setGruposManuais] = useState<Record<string, boolean>>({});

    const [popoverGrupo, setPopoverGrupo] = useState<{
        anchor: HTMLElement;
        area: AreaMenu;
    } | null>(null);

    const hoverInTimerRef = useRef<number | null>(null);
    const hoverOutTimerRef = useRef<number | null>(null);
    const popoverListRef = useRef<HTMLUListElement | null>(null);
    const popoverTriggerRef = useRef<HTMLElement | null>(null);
    const expandedListRef = useRef<HTMLUListElement | null>(null);
    const railFirstItemRef = useRef<HTMLAnchorElement | null>(null);

    const cancelarTimersHover = useCallback(() => {
        if (hoverInTimerRef.current !== null) {
            window.clearTimeout(hoverInTimerRef.current);
            hoverInTimerRef.current = null;
        }
        if (hoverOutTimerRef.current !== null) {
            window.clearTimeout(hoverOutTimerRef.current);
            hoverOutTimerRef.current = null;
        }
    }, []);

    useEffect(() => () => cancelarTimersHover(), [cancelarTimersHover]);

    function grupoEstaAberto(id: string) {
        return gruposManuais[id] ?? id === grupoAtivoAtual;
    }

    function definirGrupoAberto(id: string, aberto: boolean) {
        setGruposManuais((atual) => ({ ...atual, [id]: aberto }));
    }

    function alternarGrupo(id: string) {
        setGruposManuais((atual) => {
            const abertoAtual = atual[id] ?? id === grupoAtivoAtual;
            return { ...atual, [id]: !abertoAtual };
        });
    }

    const fecharPopover = useCallback((restaurarFoco = false) => {
        setPopoverGrupo(null);
        if (restaurarFoco) {
            requestAnimationFrame(() => popoverTriggerRef.current?.focus());
        }
    }, []);

    const recolherTemporario = useCallback(
        (restaurarFoco = false) => {
            cancelarTimersHover();
            setHoverExpandido(false);
            if (restaurarFoco) {
                requestAnimationFrame(() => railFirstItemRef.current?.focus());
            }
        },
        [cancelarTimersHover]
    );

    useEffect(() => {
        if (!hoverExpandido || fixado) return;
        const onKeyDown = (event: KeyboardEvent) => {
            if (event.key === "Escape") {
                event.preventDefault();
                recolherTemporario(true);
            }
        };
        window.addEventListener("keydown", onKeyDown);
        return () => window.removeEventListener("keydown", onKeyDown);
    }, [fixado, hoverExpandido, recolherTemporario]);

    function alternarFixacao() {
        cancelarTimersHover();
        const proximoFixado = !fixado;
        setFixado(proximoFixado);
        setHoverExpandido(false);
        setPopoverGrupo(null);
        localStorage.setItem(STORAGE_FIXED_KEY, String(proximoFixado));
        if (!proximoFixado) {
            requestAnimationFrame(() => railFirstItemRef.current?.focus());
        }
    }

    function alternarPreferenciaHover(ativo: boolean) {
        setHoverHabilitado(ativo);
        localStorage.setItem(STORAGE_HOVER_KEY, String(ativo));
        if (!ativo) {
            cancelarTimersHover();
            setHoverExpandido(false);
        }
    }

    function handleMouseEnterNav() {
        if (mobile || fixado || !hoverHabilitado || !hoverCapable || popoverGrupo) return;
        if (hoverOutTimerRef.current !== null) {
            window.clearTimeout(hoverOutTimerRef.current);
            hoverOutTimerRef.current = null;
        }
        if (hoverExpandido) return;
        if (hoverInTimerRef.current === null) {
            hoverInTimerRef.current = window.setTimeout(() => {
                hoverInTimerRef.current = null;
                setHoverExpandido(true);
            }, HOVER_INTENT_MS);
        }
    }

    function handleMouseLeaveNav() {
        if (mobile || fixado) return;
        if (hoverInTimerRef.current !== null) {
            window.clearTimeout(hoverInTimerRef.current);
            hoverInTimerRef.current = null;
        }
        if (!hoverExpandido) return;
        if (hoverOutTimerRef.current === null) {
            hoverOutTimerRef.current = window.setTimeout(() => {
                hoverOutTimerRef.current = null;
                setHoverExpandido(false);
            }, HOVER_LEAVE_MS);
        }
    }

    function abrirPopover(area: AreaMenu, anchor: HTMLElement, focarPrimeiro = false) {
        cancelarTimersHover();
        setHoverExpandido(false);
        popoverTriggerRef.current = anchor;
        const jaAberto = popoverGrupo?.area.id === area.id;
        if (jaAberto && !focarPrimeiro) {
            setPopoverGrupo(null);
            return;
        }
        setPopoverGrupo({ anchor, area });
        if (focarPrimeiro) {
            requestAnimationFrame(() => {
                popoverListRef.current?.querySelector<HTMLElement>("a, button")?.focus();
            });
        }
    }

    function handleNavegarItem(aoNavegar?: () => void, grupoDestinoId?: string) {
        cancelarTimersHover();
        setPopoverGrupo(null);
        if (grupoDestinoId) {
            setGruposManuais((atual) => (atual[grupoDestinoId] ? atual : { ...atual, [grupoDestinoId]: true }));
        }
        if (!fixado) {
            setHoverExpandido(false);
        }
        aoNavegar?.();
    }

    // Módulo principal (nível 1) e rotas diretas de topo/rodapé
    const estiloItemNavy = {
        position: "relative",
        flex: "0 0 auto",
        width: "100%",
        minHeight: layoutTokens.sidebar.alturaItemMenu,
        px: 1.25,
        py: 0.625,
        gap: 1.25,
        borderRadius: `${layoutTokens.radius.button}px`,
        color: tokens.sidebarText.secondary,
        transition: "background-color 140ms ease, color 140ms ease",
        "@media (prefers-reduced-motion: reduce)": { transition: "none" },
        "&:hover": { bgcolor: tokens.bg.sidebarHover, color: tokens.sidebarText.primary },
        "&.Mui-focusVisible": {
            outline: `2px solid ${tokens.sidebarText.accent}`,
            outlineOffset: -2,
        },
        "&.Mui-selected": {
            bgcolor: tokens.bg.sidebarSelected,
            color: tokens.sidebarText.accent,
            "&:hover": { bgcolor: tokens.bg.sidebarSelectedHover },
            "& .MuiListItemText-primary": { fontWeight: 600, color: tokens.sidebarText.primary },
        },
        "& .MuiListItemIcon-root": {
            minWidth: 20,
            color: "inherit",
            "& svg": { fontSize: layoutTokens.sidebar.tamanhoIconeMenu },
        },
        "& .MuiListItemText-primary": {
            fontSize: "13.5px",
            fontWeight: 500,
            lineHeight: 1.35,
            color: "inherit",
        },
    };

    // Rotina secundária (nível 2): mais compacta, ícone mais discreto e ligada à linha guia
    const estiloSubitemNavy = {
        position: "relative",
        flex: "0 0 auto",
        width: "100%",
        minHeight: 33,
        px: 1,
        py: 0.5,
        gap: 1,
        borderRadius: `${layoutTokens.radius.button}px`,
        color: tokens.sidebarText.submenu,
        transition: "background-color 140ms ease, color 140ms ease",
        "@media (prefers-reduced-motion: reduce)": { transition: "none" },
        "&:hover": {
            bgcolor: tokens.bg.sidebarHover,
            color: tokens.sidebarText.primary,
            "& .MuiListItemIcon-root": { color: tokens.sidebarText.primary, opacity: 1 },
        },
        "&.Mui-focusVisible": {
            outline: `2px solid ${tokens.sidebarText.accent}`,
            outlineOffset: -2,
        },
        "&.Mui-selected": {
            bgcolor: tokens.bg.sidebarSelected,
            color: tokens.sidebarText.primary,
            "&:hover": { bgcolor: tokens.bg.sidebarSelectedHover },
            "& .MuiListItemIcon-root": { color: tokens.sidebarText.accent, opacity: 1 },
            "& .MuiListItemText-primary": { fontWeight: 600, color: tokens.sidebarText.primary },
        },
        "& .MuiListItemIcon-root": {
            minWidth: 16,
            color: tokens.sidebarText.muted,
            opacity: 0.88,
            transition: "color 140ms ease, opacity 140ms ease",
            "@media (prefers-reduced-motion: reduce)": { transition: "none" },
            "& svg": { fontSize: 16 },
        },
        "& .MuiListItemText-primary": {
            fontSize: "12.75px",
            fontWeight: 500,
            lineHeight: 1.3,
            color: "inherit",
        },
    };

    const estiloItemPopover = {
        position: "relative",
        minHeight: 34,
        px: 1,
        py: 0.5,
        gap: 1,
        borderRadius: `${layoutTokens.radius.button}px`,
        color: "text.secondary",
        "&:hover": {
            bgcolor: "action.hover",
            color: "text.primary",
            "& .MuiListItemIcon-root": { color: "text.primary", opacity: 1 },
        },
        "&.Mui-focusVisible": {
            outline: `2px solid ${theme.palette.primary.main}`,
            outlineOffset: -2,
        },
        "&.Mui-selected": {
            bgcolor: tokens.action.selected,
            color: dark ? tokens.primary.main : tokens.primary.dark,
            "&:hover": { bgcolor: tokens.action.selectedHover },
            "& .MuiListItemIcon-root": { color: "inherit", opacity: 1 },
            "& .MuiListItemText-primary": { fontWeight: 600 },
        },
        "& .MuiListItemIcon-root": {
            minWidth: 16,
            color: "text.secondary",
            opacity: 0.8,
            "& svg": { fontSize: 16 },
        },
        "& .MuiListItemText-primary": { fontSize: "13px", fontWeight: 500 },
    };

    function handleAccordionGroupKeyDown(
        event: ReactKeyboardEvent<HTMLElement>,
        area: AreaMenu,
        aberto: boolean
    ) {
        if (event.key === "ArrowRight") {
            event.preventDefault();
            if (!aberto) {
                definirGrupoAberto(area.id, true);
            }
            requestAnimationFrame(() => {
                const sublista = document.getElementById(`sidebar-grupo-${area.id}`);
                sublista?.querySelector<HTMLElement>("a, button")?.focus();
            });
        } else if (event.key === "ArrowLeft" && aberto) {
            event.preventDefault();
            definirGrupoAberto(area.id, false);
        }
    }

    function renderizarIndicadorVerticalAtivo(esquerdaPx: string, cor: string, altura = 18) {
        return (
            <Box
                component="span"
                aria-hidden="true"
                sx={{
                    position: "absolute",
                    left: esquerdaPx,
                    top: "50%",
                    transform: "translateY(-50%)",
                    width: "3px",
                    height: `${altura}px`,
                    borderRadius: "999px",
                    bgcolor: cor,
                    pointerEvents: "none",
                }}
            />
        );
    }

    function renderizarArvoreCompleta(aoNavegar?: () => void) {
        return (
            <Stack sx={{ height: "100%", minHeight: 0, overflow: "hidden", bgcolor: tokens.bg.sidebar, color: tokens.sidebarText.primary }}>
                {/* Cabeçalho fixo da marca e controle de fixação */}
                <Stack
                    direction="row"
                    sx={{
                        height: layoutTokens.header.altura,
                        px: 1.75,
                        alignItems: "center",
                        justifyContent: "space-between",
                        borderBottom: "1px solid",
                        borderColor: tokens.sidebarText.border,
                        flexShrink: 0,
                    }}
                >
                    <Box
                        component={Link}
                        to="/dashboard"
                        onClick={() => handleNavegarItem(aoNavegar)}
                        sx={{
                            display: "inline-flex",
                            alignItems: "center",
                            textDecoration: "none",
                            color: "inherit",
                            minWidth: 0,
                            borderRadius: `${layoutTokens.radius.button}px`,
                            "&:focus-visible": {
                                outline: `2px solid ${tokens.sidebarText.accent}`,
                                outlineOffset: 3,
                            },
                        }}
                    >
                        <NovexaBrand tone="dark" subtitle="ERP & PDV" symbolSize={28} compact />
                    </Box>

                    {mobile ? (
                        <IconButton
                            aria-label="Fechar menu"
                            size="small"
                            onClick={aoFecharMobile}
                            sx={{
                                color: tokens.sidebarText.secondary,
                                "&:hover": { color: tokens.sidebarText.primary, bgcolor: tokens.bg.sidebarHover },
                                "&.Mui-focusVisible": { outline: `2px solid ${tokens.sidebarText.accent}` },
                            }}
                        >
                            <CloseRoundedIcon fontSize="small" />
                        </IconButton>
                    ) : (
                        <Tooltip title={fixado ? "Desafixar e recolher menu" : "Fixar menu expandido"}>
                            <IconButton
                                aria-label={fixado ? "Desafixar menu" : "Fixar menu"}
                                aria-pressed={fixado}
                                size="small"
                                onClick={alternarFixacao}
                                sx={{
                                    color: fixado ? tokens.sidebarText.accent : tokens.sidebarText.secondary,
                                    bgcolor: fixado ? tokens.bg.sidebarSelected : "transparent",
                                    "&:hover": {
                                        color: tokens.sidebarText.primary,
                                        bgcolor: tokens.bg.sidebarHover,
                                    },
                                    "&.Mui-focusVisible": { outline: `2px solid ${tokens.sidebarText.accent}` },
                                }}
                            >
                                {fixado ? <PushPinRoundedIcon fontSize="small" /> : <PushPinOutlinedIcon fontSize="small" />}
                            </IconButton>
                        </Tooltip>
                    )}
                </Stack>

                {/* CTA principal PDV fixo abaixo do cabeçalho */}
                <Box sx={{ px: 1.5, pt: 1.5, pb: 1, flexShrink: 0 }}>
                    <Button
                        component={Link}
                        to={obterCaminhoDaRota(rotaPdv)}
                        onClick={() => handleNavegarItem(aoNavegar)}
                        fullWidth
                        variant="contained"
                        color="primary"
                        startIcon={rotaPdv.icone}
                        sx={{
                            justifyContent: "flex-start",
                            minHeight: 40,
                            px: 1.5,
                            fontSize: "13.5px",
                            fontWeight: 600,
                            "&.Mui-focusVisible": {
                                outline: `2px solid ${tokens.sidebarText.accent}`,
                                outlineOffset: 2,
                            },
                        }}
                    >
                        Abrir PDV
                    </Button>
                </Box>

                {/* Área de navegação com rolagem independente e múltipla expansão simultânea */}
                <List
                    ref={expandedListRef}
                    aria-label="Áreas do sistema"
                    sx={{
                        flex: 1,
                        minHeight: 0,
                        overflowY: "auto",
                        overflowX: "hidden",
                        scrollbarGutter: "stable",
                        px: 1.25,
                        py: 0.5,
                        display: "flex",
                        flexDirection: "column",
                        gap: 0.375,
                        scrollbarWidth: "thin",
                        scrollbarColor: `${tokens.sidebarText.guide} transparent`,
                        "&::-webkit-scrollbar": { width: 6 },
                        "&::-webkit-scrollbar-track": { background: "transparent" },
                        "&::-webkit-scrollbar-thumb": {
                            backgroundColor: tokens.sidebarText.guide,
                            borderRadius: "999px",
                        },
                        "&::-webkit-scrollbar-thumb:hover": {
                            backgroundColor: tokens.sidebarText.muted,
                        },
                    }}
                >
                    {areasPrincipais.map((area) => {
                        const ativo = itemMenuAtivo(area, location.pathname, location.search);

                        if (area.destinoDireto) {
                            return (
                                <ListItemButton
                                    key={area.id}
                                    component={Link}
                                    to={area.destinoDireto}
                                    selected={ativo}
                                    aria-current={ativo ? "page" : undefined}
                                    onClick={() => handleNavegarItem(aoNavegar)}
                                    sx={estiloItemNavy}
                                >
                                    {ativo && renderizarIndicadorVerticalAtivo("3px", tokens.sidebarText.accent, 18)}
                                    <ListItemIcon>{area.icone}</ListItemIcon>
                                    <ListItemText primary={area.titulo} />
                                </ListItemButton>
                            );
                        }

                        const aberto = grupoEstaAberto(area.id);

                        return (
                            <Box key={area.id}>
                                <ListItemButton
                                    id={`sidebar-trigger-${area.id}`}
                                    component="button"
                                    type="button"
                                    onClick={() => alternarGrupo(area.id)}
                                    onKeyDown={(e) => handleAccordionGroupKeyDown(e, area, aberto)}
                                    aria-expanded={aberto}
                                    aria-controls={`sidebar-grupo-${area.id}`}
                                    sx={{
                                        ...estiloItemNavy,
                                        width: "100%",
                                        bgcolor: ativo
                                            ? tokens.bg.sidebarActiveParent
                                            : aberto
                                              ? tokens.bg.sidebarGroupOpen
                                              : "transparent",
                                        color: ativo || aberto ? tokens.sidebarText.primary : tokens.sidebarText.secondary,
                                        "&:hover": {
                                            bgcolor: ativo ? tokens.bg.sidebarSelectedHover : tokens.bg.sidebarHover,
                                            color: tokens.sidebarText.primary,
                                        },
                                        "& .MuiListItemText-primary": {
                                            fontSize: "13.5px",
                                            fontWeight: ativo || aberto ? 600 : 500,
                                            color: "inherit",
                                        },
                                    }}
                                >
                                    <ListItemIcon sx={{ color: ativo ? tokens.sidebarText.accent : "inherit" }}>
                                        {area.icone}
                                    </ListItemIcon>
                                    <ListItemText primary={area.titulo} />
                                    {ativo && (
                                        <Box
                                            component="span"
                                            aria-hidden="true"
                                            sx={{
                                                width: 6,
                                                height: 6,
                                                borderRadius: "50%",
                                                bgcolor: tokens.sidebarText.accent,
                                                flexShrink: 0,
                                                mr: 0.25,
                                            }}
                                        />
                                    )}
                                    {aberto ? (
                                        <ExpandLessRoundedIcon sx={{ fontSize: 18, color: tokens.sidebarText.muted }} />
                                    ) : (
                                        <ExpandMoreRoundedIcon sx={{ fontSize: 18, color: tokens.sidebarText.muted }} />
                                    )}
                                </ListItemButton>

                                <Collapse in={aberto} timeout={150} unmountOnExit>
                                    <List
                                        id={`sidebar-grupo-${area.id}`}
                                        component="div"
                                        disablePadding
                                        onKeyDown={(e) => {
                                            if (e.key === "ArrowLeft") {
                                                e.preventDefault();
                                                definirGrupoAberto(area.id, false);
                                                document.getElementById(`sidebar-trigger-${area.id}`)?.focus();
                                            }
                                        }}
                                        sx={{
                                            ml: "19px",
                                            pl: "10px",
                                            my: 0.375,
                                            borderLeft: "1.5px solid",
                                            borderColor: ativo ? tokens.sidebarText.border : tokens.sidebarText.guide,
                                            display: "flex",
                                            flexDirection: "column",
                                            gap: "2px",
                                        }}
                                    >
                                        {area.filhos.map((item) => {
                                            const subAtivo = itemMenuAtivo(item, location.pathname, location.search);
                                            const iconeSubmenu = item.icone ?? item.rota.icone;
                                            return (
                                                <ListItemButton
                                                    key={item.id}
                                                    component={Link}
                                                    to={obterCaminhoDaRota(item.rota)}
                                                    selected={subAtivo}
                                                    aria-current={subAtivo ? "page" : undefined}
                                                    onClick={() => handleNavegarItem(aoNavegar, area.id)}
                                                    sx={estiloSubitemNavy}
                                                >
                                                    {subAtivo &&
                                                        renderizarIndicadorVerticalAtivo(
                                                            "-12px",
                                                            tokens.sidebarText.accent,
                                                            16
                                                        )}
                                                    {iconeSubmenu && (
                                                        <ListItemIcon aria-hidden="true">{iconeSubmenu}</ListItemIcon>
                                                    )}
                                                    <ListItemText primary={item.titulo ?? item.rota.titulo} />
                                                </ListItemButton>
                                            );
                                        })}
                                    </List>
                                </Collapse>
                            </Box>
                        );
                    })}
                </List>

                {/* Rodapé fixo: Configurações + preferência de expansão por hover */}
                <Box sx={{ borderTop: "1px solid", borderColor: tokens.sidebarText.border, flexShrink: 0 }}>
                    {areasRodape.length > 0 && (
                        <List sx={{ px: 1.25, pt: 0.75, pb: !mobile && hoverCapable ? 0.25 : 0.75 }}>
                            {areasRodape.map((area) => {
                                const ativo = itemMenuAtivo(area, location.pathname, location.search);
                                return (
                                    <ListItemButton
                                        key={area.id}
                                        component={Link}
                                        to={area.destinoDireto ?? "/configuracoes"}
                                        selected={ativo}
                                        aria-current={ativo ? "page" : undefined}
                                        onClick={() => handleNavegarItem(aoNavegar)}
                                        sx={estiloItemNavy}
                                    >
                                        {ativo && renderizarIndicadorVerticalAtivo("3px", tokens.sidebarText.accent, 18)}
                                        <ListItemIcon>{area.icone}</ListItemIcon>
                                        <ListItemText primary={area.titulo} />
                                    </ListItemButton>
                                );
                            })}
                        </List>
                    )}

                    {!mobile && hoverCapable && (
                        <Stack
                            component="label"
                            direction="row"
                            sx={{
                                px: 2,
                                py: 0.75,
                                minHeight: 38,
                                alignItems: "center",
                                justifyContent: "space-between",
                                cursor: "pointer",
                                color: tokens.sidebarText.secondary,
                                "&:hover": { color: tokens.sidebarText.primary },
                            }}
                        >
                            <Typography sx={{ fontSize: "12px", fontWeight: 500, userSelect: "none" }}>
                                Expandir ao passar o mouse
                            </Typography>
                            <Switch
                                size="small"
                                checked={hoverHabilitado}
                                onChange={(e) => alternarPreferenciaHover(e.target.checked)}
                                slotProps={{ input: { "aria-label": "Expandir ao passar o mouse" } }}
                                sx={{
                                    "& .MuiSwitch-track": { bgcolor: "rgba(148, 163, 184, 0.35)" },
                                    "& .MuiSwitch-switchBase.Mui-checked": { color: tokens.sidebarText.accent },
                                    "& .MuiSwitch-switchBase.Mui-checked + .MuiSwitch-track": {
                                        bgcolor: tokens.sidebarText.accent,
                                    },
                                }}
                            />
                        </Stack>
                    )}
                    <Typography
                        component="p"
                        sx={{ px: 2, py: 1, textAlign: "center", fontSize: "11px", color: tokens.sidebarText.secondary }}
                    >
                        NOVEXA ERP · v{import.meta.env.VITE_APP_VERSION}
                    </Typography>
                </Box>
            </Stack>
        );
    }

    // Mobile (< 600px): Drawer completo + Bottom Navigation Bar (Início, PDV, Vendas, Mais)
    if (mobile) {
        const bottomValue =
            location.pathname === "/dashboard"
                ? "dashboard"
                : location.pathname.startsWith("/pdv")
                  ? "pdv"
                  : location.pathname.startsWith("/vendas")
                    ? "vendas"
                    : "mais";

        return (
            <>
                <Drawer
                    anchor="left"
                    open={mobileAberto}
                    onClose={aoFecharMobile}
                    ModalProps={{ keepMounted: false }}
                    slotProps={{
                        paper: {
                            sx: {
                                width: 276,
                                maxWidth: "85vw",
                                bgcolor: tokens.bg.sidebar,
                                borderRight: "1px solid",
                                borderColor: tokens.sidebarText.border,
                                overscrollBehavior: "contain",
                            },
                        },
                    }}
                >
                    <Box component="nav" aria-label="Menu principal" sx={{ height: "100%" }}>
                        {renderizarArvoreCompleta(aoFecharMobile)}
                    </Box>
                </Drawer>

                <Paper
                    component="nav"
                    aria-label="Atalhos rápidos"
                    elevation={0}
                    sx={{
                        position: "fixed",
                        bottom: 0,
                        left: 0,
                        right: 0,
                        zIndex: theme.zIndex.appBar,
                        borderTop: "1px solid",
                        borderColor: "divider",
                        borderRadius: 0,
                        bgcolor: tokens.bg.header,
                        pb: "env(safe-area-inset-bottom)",
                    }}
                >
                    <BottomNavigation
                        showLabels
                        value={bottomValue}
                        sx={{
                            height: layoutTokens.mobileBottomNav.altura,
                            bgcolor: "transparent",
                            "& .MuiBottomNavigationAction-root": {
                                minWidth: 0,
                                py: 0.75,
                                color: "text.secondary",
                                touchAction: "manipulation",
                                "&.Mui-selected": { color: "primary.main" },
                            },
                            "& .MuiBottomNavigationAction-label": {
                                fontSize: "11px",
                                fontWeight: 600,
                                "&.Mui-selected": { fontSize: "11px" },
                            },
                        }}
                    >
                        <BottomNavigationAction
                            value="dashboard"
                            label="Início"
                            icon={<DashboardRoundedIcon sx={{ fontSize: 20 }} />}
                            component={Link}
                            to="/dashboard"
                        />
                        <BottomNavigationAction
                            value="pdv"
                            label="PDV"
                            icon={<AddShoppingCartRoundedIcon sx={{ fontSize: 20 }} />}
                            component={Link}
                            to={obterCaminhoDaRota(rotaPdv)}
                        />
                        <BottomNavigationAction
                            value="vendas"
                            label="Vendas"
                            icon={<ReceiptLongRoundedIcon sx={{ fontSize: 20 }} />}
                            component={Link}
                            to="/vendas"
                        />
                        <BottomNavigationAction
                            value="mais"
                            label="Mais"
                            aria-expanded={mobileAberto}
                            icon={<MenuRoundedIcon sx={{ fontSize: 20 }} />}
                            onClick={aoAbrirMobile}
                        />
                    </BottomNavigation>
                </Paper>
            </>
        );
    }

    // Desktop / Tablet (>= 600px): reserva 244px se fixado ou 64px se recolhido (hover não desloca layout)
    const larguraReservada = fixado ? layoutTokens.sidebar.expandida : layoutTokens.sidebar.recolhida;
    const exibirExpandida = fixado || hoverExpandido;
    const larguraPainel = exibirExpandida ? layoutTokens.sidebar.expandida : layoutTokens.sidebar.recolhida;

    return (
        <Box
            sx={{
                width: larguraReservada,
                flexShrink: 0,
                transition: "width 160ms ease",
                "@media (prefers-reduced-motion: reduce)": { transition: "none" },
            }}
        >
            <ClickAwayListener
                onClickAway={() => {
                    if (!fixado && hoverExpandido) {
                        recolherTemporario(false);
                    }
                }}
            >
                <Box
                    component="nav"
                    aria-label="Menu principal"
                    onMouseEnter={handleMouseEnterNav}
                    onMouseLeave={handleMouseLeaveNav}
                    sx={{
                        position: "fixed",
                        left: 0,
                        top: 0,
                        height: "100dvh",
                        width: larguraPainel,
                        zIndex: theme.zIndex.drawer,
                        bgcolor: tokens.bg.sidebar,
                        color: tokens.sidebarText.primary,
                        borderRight: "1px solid",
                        borderColor: tokens.sidebarText.border,
                        boxShadow:
                            !fixado && hoverExpandido
                                ? dark
                                    ? visualTokens.shadow.elevatedDark
                                    : visualTokens.shadow.elevated
                                : "none",
                        overflow: "hidden",
                        transition: "width 160ms ease, box-shadow 160ms ease",
                        "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                    }}
                >
                    {exibirExpandida ? (
                        renderizarArvoreCompleta()
                    ) : (
                        <Stack sx={{ height: "100%", alignItems: "center" }}>
                            {/* Topo do rail com símbolo N original */}
                            <Stack
                                sx={{
                                    height: layoutTokens.header.altura,
                                    width: "100%",
                                    alignItems: "center",
                                    justifyContent: "center",
                                    borderBottom: "1px solid",
                                    borderColor: tokens.sidebarText.border,
                                    flexShrink: 0,
                                }}
                            >
                                <Tooltip title="Expandir e fixar menu" placement="right">
                                    <IconButton
                                        aria-label="Expandir menu"
                                        size="small"
                                        onClick={alternarFixacao}
                                        sx={{
                                            width: 40,
                                            height: 40,
                                            borderRadius: `${layoutTokens.radius.button}px`,
                                            "&:hover": { bgcolor: tokens.bg.sidebarHover },
                                            "&.Mui-focusVisible": {
                                                outline: `2px solid ${tokens.sidebarText.accent}`,
                                                outlineOffset: -2,
                                            },
                                        }}
                                    >
                                        <NovexaSymbol size={24} decorative />
                                    </IconButton>
                                </Tooltip>
                            </Stack>

                            {/* Atalho rápido Abrir PDV */}
                            <Box sx={{ py: 1.25 }}>
                                <Tooltip title="Abrir PDV" placement="right">
                                    <IconButton
                                        ref={railFirstItemRef}
                                        component={Link}
                                        to={obterCaminhoDaRota(rotaPdv)}
                                        aria-label="Abrir PDV"
                                        sx={{
                                            width: 40,
                                            height: 40,
                                            bgcolor: "primary.main",
                                            color: "primary.contrastText",
                                            borderRadius: `${layoutTokens.radius.button}px`,
                                            "&:hover": { bgcolor: "primary.dark" },
                                            "&.Mui-focusVisible": {
                                                outline: `2px solid ${tokens.sidebarText.accent}`,
                                                outlineOffset: 2,
                                            },
                                        }}
                                    >
                                        {rotaPdv.icone}
                                    </IconButton>
                                </Tooltip>
                            </Box>

                            <Divider flexItem sx={{ mx: 1.25, borderColor: tokens.sidebarText.border }} />

                            {/* Áreas compactas */}
                            <Stack
                                aria-label="Áreas compactas"
                                sx={{
                                    flex: 1,
                                    minHeight: 0,
                                    overflowY: "auto",
                                    py: 1,
                                    gap: 0.75,
                                    alignItems: "center",
                                    width: "100%",
                                    scrollbarWidth: "none",
                                }}
                            >
                                {areasPrincipais.map((area) => {
                                    const ativo = itemMenuAtivo(area, location.pathname, location.search);
                                    if (area.destinoDireto) {
                                        return (
                                            <Tooltip key={area.id} title={area.titulo} placement="right">
                                                <IconButton
                                                    component={Link}
                                                    to={area.destinoDireto}
                                                    aria-label={area.titulo}
                                                    aria-current={ativo ? "page" : undefined}
                                                    sx={{
                                                        position: "relative",
                                                        width: 40,
                                                        height: 40,
                                                        borderRadius: `${layoutTokens.radius.button}px`,
                                                        bgcolor: ativo ? tokens.bg.sidebarSelected : "transparent",
                                                        color: ativo
                                                            ? tokens.sidebarText.accent
                                                            : tokens.sidebarText.secondary,
                                                        "&:hover": {
                                                            bgcolor: tokens.bg.sidebarHover,
                                                            color: tokens.sidebarText.primary,
                                                        },
                                                        "&.Mui-focusVisible": {
                                                            outline: `2px solid ${tokens.sidebarText.accent}`,
                                                            outlineOffset: -2,
                                                        },
                                                    }}
                                                >
                                                    {ativo && renderizarIndicadorVerticalAtivo("2px", tokens.sidebarText.accent, 16)}
                                                    {area.icone}
                                                </IconButton>
                                            </Tooltip>
                                        );
                                    }

                                    const aberto = popoverGrupo?.area.id === area.id;
                                    return (
                                        <Tooltip key={area.id} title={area.titulo} placement="right">
                                            <IconButton
                                                aria-label={area.titulo}
                                                aria-expanded={aberto}
                                                aria-haspopup="menu"
                                                onClick={(event) => abrirPopover(area, event.currentTarget)}
                                                onKeyDown={(event) => {
                                                    if (
                                                        event.key === "ArrowRight" ||
                                                        event.key === "Enter" ||
                                                        event.key === " "
                                                    ) {
                                                        event.preventDefault();
                                                        abrirPopover(area, event.currentTarget, true);
                                                    }
                                                }}
                                                sx={{
                                                    position: "relative",
                                                    width: 40,
                                                    height: 40,
                                                    borderRadius: `${layoutTokens.radius.button}px`,
                                                    bgcolor: ativo
                                                        ? tokens.bg.sidebarSelected
                                                        : aberto
                                                          ? tokens.bg.sidebarHover
                                                          : "transparent",
                                                    color:
                                                        ativo || aberto
                                                            ? tokens.sidebarText.accent
                                                            : tokens.sidebarText.secondary,
                                                    "&:hover": {
                                                        bgcolor: tokens.bg.sidebarHover,
                                                        color: tokens.sidebarText.primary,
                                                    },
                                                    "&.Mui-focusVisible": {
                                                        outline: `2px solid ${tokens.sidebarText.accent}`,
                                                        outlineOffset: -2,
                                                    },
                                                }}
                                            >
                                                {ativo && renderizarIndicadorVerticalAtivo("2px", tokens.sidebarText.accent, 16)}
                                                {area.icone}
                                            </IconButton>
                                        </Tooltip>
                                    );
                                })}
                            </Stack>

                            <Divider flexItem sx={{ mx: 1.25, borderColor: tokens.sidebarText.border }} />

                            {/* Rodapé recolhido: Configurações + Fixar menu */}
                            <Stack sx={{ py: 1, gap: 0.5, alignItems: "center" }}>
                                {areasRodape.map((area) => {
                                    const ativo = itemMenuAtivo(area, location.pathname, location.search);
                                    return (
                                        <Tooltip key={area.id} title={area.titulo} placement="right">
                                            <IconButton
                                                component={Link}
                                                to={area.destinoDireto ?? "/configuracoes"}
                                                aria-label={area.titulo}
                                                aria-current={ativo ? "page" : undefined}
                                                sx={{
                                                    position: "relative",
                                                    width: 40,
                                                    height: 40,
                                                    borderRadius: `${layoutTokens.radius.button}px`,
                                                    bgcolor: ativo ? tokens.bg.sidebarSelected : "transparent",
                                                    color: ativo
                                                        ? tokens.sidebarText.accent
                                                        : tokens.sidebarText.secondary,
                                                    "&:hover": {
                                                        bgcolor: tokens.bg.sidebarHover,
                                                        color: tokens.sidebarText.primary,
                                                    },
                                                    "&.Mui-focusVisible": {
                                                        outline: `2px solid ${tokens.sidebarText.accent}`,
                                                        outlineOffset: -2,
                                                    },
                                                }}
                                            >
                                                {ativo && renderizarIndicadorVerticalAtivo("2px", tokens.sidebarText.accent, 16)}
                                                {area.icone}
                                            </IconButton>
                                        </Tooltip>
                                    );
                                })}
                                <Tooltip title="Fixar menu expandido" placement="right">
                                    <IconButton
                                        aria-label="Fixar menu"
                                        aria-pressed={false}
                                        size="small"
                                        onClick={alternarFixacao}
                                        sx={{
                                            width: 40,
                                            height: 36,
                                            color: tokens.sidebarText.muted,
                                            "&:hover": {
                                                bgcolor: tokens.bg.sidebarHover,
                                                color: tokens.sidebarText.primary,
                                            },
                                            "&.Mui-focusVisible": {
                                                outline: `2px solid ${tokens.sidebarText.accent}`,
                                                outlineOffset: -2,
                                            },
                                        }}
                                    >
                                        <ChevronRightRoundedIcon fontSize="small" />
                                    </IconButton>
                                </Tooltip>
                            </Stack>

                            {/* Submenu flutuante com hierarquia, ícones e guia vertical */}
                            <Popover
                                open={Boolean(popoverGrupo)}
                                anchorEl={popoverGrupo?.anchor ?? null}
                                onClose={() => fecharPopover(true)}
                                anchorOrigin={{ vertical: "top", horizontal: "right" }}
                                transformOrigin={{ vertical: "top", horizontal: "left" }}
                                slotProps={{
                                    paper: {
                                        sx: { ml: 1, minWidth: 236, p: 0.75 },
                                    },
                                }}
                            >
                                {popoverGrupo && (
                                    <Box
                                        role="region"
                                        aria-label={`Funções de ${popoverGrupo.area.titulo}`}
                                        onKeyDown={(event) => {
                                            if (event.key === "ArrowLeft") {
                                                event.preventDefault();
                                                fecharPopover(true);
                                            } else if (event.key === "ArrowDown" || event.key === "ArrowUp") {
                                                const items = Array.from(
                                                    popoverListRef.current?.querySelectorAll<HTMLElement>("a, button") ??
                                                        []
                                                );
                                                if (!items.length) return;
                                                const idx = items.indexOf(document.activeElement as HTMLElement);
                                                event.preventDefault();
                                                const nextIdx =
                                                    event.key === "ArrowDown"
                                                        ? (idx + 1) % items.length
                                                        : (idx - 1 + items.length) % items.length;
                                                items[nextIdx]?.focus();
                                            }
                                        }}
                                    >
                                        <Stack
                                            direction="row"
                                            spacing={1}
                                            sx={{
                                                alignItems: "center",
                                                px: 1.25,
                                                py: 0.75,
                                                mb: 0.5,
                                                borderBottom: "1px solid",
                                                borderColor: "divider",
                                                color: "text.primary",
                                                "& svg": { fontSize: 16, color: "primary.main" },
                                            }}
                                        >
                                            {popoverGrupo.area.icone}
                                            <Typography sx={{ fontSize: "12.5px", fontWeight: 700, color: "inherit" }}>
                                                {popoverGrupo.area.titulo}
                                            </Typography>
                                        </Stack>
                                        <List
                                            ref={popoverListRef}
                                            disablePadding
                                            sx={{
                                                ml: "14px",
                                                pl: "8px",
                                                borderLeft: "1.5px solid",
                                                borderColor: "divider",
                                                display: "flex",
                                                flexDirection: "column",
                                                gap: "2px",
                                            }}
                                        >
                                            {popoverGrupo.area.filhos.map((item) => {
                                                const subAtivo = itemMenuAtivo(
                                                    item,
                                                    location.pathname,
                                                    location.search
                                                );
                                                const iconeSubmenu = item.icone ?? item.rota.icone;
                                                return (
                                                    <ListItemButton
                                                        key={item.id}
                                                        component={Link}
                                                        to={obterCaminhoDaRota(item.rota)}
                                                        selected={subAtivo}
                                                        aria-current={subAtivo ? "page" : undefined}
                                                        onClick={() => fecharPopover(false)}
                                                        sx={estiloItemPopover}
                                                    >
                                                        {subAtivo &&
                                                            renderizarIndicadorVerticalAtivo(
                                                                "-10px",
                                                                theme.palette.primary.main,
                                                                16
                                                            )}
                                                        {iconeSubmenu && (
                                                            <ListItemIcon aria-hidden="true">{iconeSubmenu}</ListItemIcon>
                                                        )}
                                                        <ListItemText primary={item.titulo ?? item.rota.titulo} />
                                                    </ListItemButton>
                                                );
                                            })}
                                        </List>
                                    </Box>
                                )}
                            </Popover>
                        </Stack>
                    )}
                </Box>
            </ClickAwayListener>
        </Box>
    );
}
