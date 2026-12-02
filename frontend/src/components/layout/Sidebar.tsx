import AddShoppingCartRoundedIcon from "@mui/icons-material/AddShoppingCartRounded";
import ChevronLeftRoundedIcon from "@mui/icons-material/ChevronLeftRounded";
import ChevronRightRoundedIcon from "@mui/icons-material/ChevronRightRounded";
import CloseRoundedIcon from "@mui/icons-material/CloseRounded";
import DashboardRoundedIcon from "@mui/icons-material/DashboardRounded";
import ExpandLessRoundedIcon from "@mui/icons-material/ExpandLessRounded";
import ExpandMoreRoundedIcon from "@mui/icons-material/ExpandMoreRounded";
import Inventory2RoundedIcon from "@mui/icons-material/Inventory2Rounded";
import MenuRoundedIcon from "@mui/icons-material/MenuRounded";
import {
    BottomNavigation,
    BottomNavigationAction,
    Box,
    Button,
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
    Tooltip,
    Typography,
    useMediaQuery,
    useTheme,
} from "@mui/material";
import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import {
    itemMenuAtivo,
    menuPrincipal,
    obterCaminhoDaRota,
    rotaPdv,
    type AreaMenu,
} from "../../routes/navigation";
import { obterTokensSemanticos } from "../../theme/tokens";
import { layoutTokens } from "./layoutTokens";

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
    const tokens = obterTokensSemanticos(theme.palette.mode);
    const mobile = useMediaQuery(theme.breakpoints.down("sm"));

    const [expandida, setExpandida] = useState(
        () => localStorage.getItem("novexa-menu-fixed") !== "false"
    );

    const areasPrincipais = menuPrincipal.filter((area) => !area.rodape);
    const areasRodape = menuPrincipal.filter((area) => area.rodape);

    const grupoAtivoAtual =
        areasPrincipais.find(
            (area) => !area.destinoDireto && itemMenuAtivo(area, location.pathname, location.search)
        )?.id ?? null;

    const [gruposAbertos, setGruposAbertos] = useState<Record<string, boolean>>(() => {
        const iniciais: Record<string, boolean> = {};
        for (const area of areasPrincipais) {
            if (!area.destinoDireto) {
                iniciais[area.id] = area.id === grupoAtivoAtual || area.id === "vendas" || area.id === "cadastros";
            }
        }
        return iniciais;
    });

    const [popoverGrupo, setPopoverGrupo] = useState<{
        anchor: HTMLElement;
        area: AreaMenu;
    } | null>(null);

    function alternarExpandida() {
        const proximo = !expandida;
        setExpandida(proximo);
        setPopoverGrupo(null);
        localStorage.setItem("novexa-menu-fixed", String(proximo));
    }

    function alternarGrupo(id: string) {
        setGruposAbertos((atual) => ({ ...atual, [id]: !(atual[id] ?? id === grupoAtivoAtual) }));
    }

    function fecharPopover() {
        setPopoverGrupo(null);
    }

    const estiloItemBase = {
        flex: "0 0 auto",
        width: "100%",
        minHeight: layoutTokens.sidebar.alturaItemMenu,
        px: 1.25,
        py: 0.625,
        gap: 1.25,
        borderRadius: `${layoutTokens.radius.button}px`,
        color: "text.secondary",
        transition: "background-color 140ms ease, color 140ms ease",
        "@media (prefers-reduced-motion: reduce)": { transition: "none" },
        "&:hover": { bgcolor: "action.hover", color: "text.primary" },
        "&.Mui-selected": {
            bgcolor: tokens.action.selected,
            color: theme.palette.mode === "dark" ? tokens.primary.main : tokens.primary.dark,
            "&:hover": { bgcolor: tokens.action.selectedHover },
            "& .MuiListItemText-primary": { fontWeight: 600 },
        },
        "& .MuiListItemIcon-root": {
            minWidth: 20,
            color: "inherit",
            "& svg": { fontSize: layoutTokens.sidebar.tamanhoIconeMenu },
        },
        "& .MuiListItemText-primary": { fontSize: "13.5px", fontWeight: 500, lineHeight: 1.35 },
    };

    const estiloSubitem = {
        ...estiloItemBase,
        minHeight: 34,
        pl: 4.5,
        pr: 1.25,
        "& .MuiListItemText-primary": { fontSize: "13px", fontWeight: 500, lineHeight: 1.35 },
    };

    function renderizarArvoreCompleta(aoNavegar?: () => void) {
        return (
            <Stack sx={{ height: "100%", bgcolor: tokens.bg.sidebar }}>
                {/* Cabeçalho da Sidebar */}
                <Stack
                    direction="row"
                    sx={{
                        height: layoutTokens.header.altura,
                        px: 1.75,
                        alignItems: "center",
                        justifyContent: "space-between",
                        borderBottom: "1px solid",
                        borderColor: "divider",
                        flexShrink: 0,
                    }}
                >
                    <Stack
                        component={Link}
                        to="/dashboard"
                        onClick={aoNavegar}
                        direction="row"
                        spacing={1.25}
                        sx={{
                            alignItems: "center",
                            textDecoration: "none",
                            color: "inherit",
                            minWidth: 0,
                            borderRadius: `${layoutTokens.radius.button}px`,
                        }}
                    >
                        <Box
                            aria-hidden="true"
                            sx={{
                                width: 28,
                                height: 28,
                                flexShrink: 0,
                                borderRadius: "6px",
                                bgcolor: "primary.main",
                                color: "primary.contrastText",
                                display: "grid",
                                placeItems: "center",
                                fontWeight: 800,
                                fontSize: "15px",
                                lineHeight: 1,
                            }}
                        >
                            N
                        </Box>
                        <Box sx={{ minWidth: 0 }}>
                            <Typography
                                sx={{
                                    fontSize: "15px",
                                    fontWeight: 800,
                                    lineHeight: 1.1,
                                    color: "text.primary",
                                }}
                            >
                                NOVEXA
                            </Typography>
                            <Typography
                                variant="caption"
                                sx={{ display: "block", fontSize: "10.5px", color: "text.secondary", lineHeight: 1.2 }}
                            >
                                Gestão &amp; PDV
                            </Typography>
                        </Box>
                    </Stack>

                    {mobile ? (
                        <IconButton aria-label="Fechar menu" size="small" onClick={aoFecharMobile}>
                            <CloseRoundedIcon fontSize="small" />
                        </IconButton>
                    ) : (
                        <Tooltip title="Recolher menu">
                            <IconButton
                                aria-label="Recolher menu"
                                size="small"
                                onClick={alternarExpandida}
                                sx={{ color: "text.secondary" }}
                            >
                                <ChevronLeftRoundedIcon fontSize="small" />
                            </IconButton>
                        </Tooltip>
                    )}
                </Stack>

                {/* CTA principal PDV */}
                <Box sx={{ px: 1.5, pt: 1.5, pb: 1, flexShrink: 0 }}>
                    <Button
                        component={Link}
                        to={obterCaminhoDaRota(rotaPdv)}
                        onClick={aoNavegar}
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
                        }}
                    >
                        Abrir PDV
                    </Button>
                </Box>

                {/* Árvore de navegação 1-clique */}
                <List
                    aria-label="Áreas do sistema"
                    sx={{
                        flex: 1,
                        minHeight: 0,
                        overflowY: "auto",
                        px: 1.25,
                        py: 0.5,
                        display: "flex",
                        flexDirection: "column",
                        gap: 0.25,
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
                                    onClick={aoNavegar}
                                    sx={estiloItemBase}
                                >
                                    <ListItemIcon>{area.icone}</ListItemIcon>
                                    <ListItemText primary={area.titulo} />
                                </ListItemButton>
                            );
                        }

                        const aberto = gruposAbertos[area.id] ?? area.id === grupoAtivoAtual;

                        return (
                            <Box key={area.id}>
                                <ListItemButton
                                    component="button"
                                    type="button"
                                    onClick={() => alternarGrupo(area.id)}
                                    aria-expanded={aberto}
                                    sx={{
                                        ...estiloItemBase,
                                        width: "100%",
                                        color: ativo ? "text.primary" : "text.secondary",
                                        "& .MuiListItemText-primary": {
                                            fontSize: "13.5px",
                                            fontWeight: ativo ? 600 : 500,
                                        },
                                    }}
                                >
                                    <ListItemIcon>{area.icone}</ListItemIcon>
                                    <ListItemText primary={area.titulo} />
                                    {aberto ? (
                                        <ExpandLessRoundedIcon sx={{ fontSize: 18, color: "text.secondary" }} />
                                    ) : (
                                        <ExpandMoreRoundedIcon sx={{ fontSize: 18, color: "text.secondary" }} />
                                    )}
                                </ListItemButton>

                                <Collapse in={aberto} timeout={150} unmountOnExit>
                                    <List component="div" disablePadding sx={{ mt: 0.25, mb: 0.5, display: "flex", flexDirection: "column", gap: 0.25 }}>
                                        {area.filhos.map((item) => {
                                            const subAtivo = itemMenuAtivo(item, location.pathname, location.search);
                                            return (
                                                <ListItemButton
                                                    key={item.id}
                                                    component={Link}
                                                    to={obterCaminhoDaRota(item.rota)}
                                                    selected={subAtivo}
                                                    aria-current={subAtivo ? "page" : undefined}
                                                    onClick={aoNavegar}
                                                    sx={estiloSubitem}
                                                >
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

                {/* Rodapé fixo: Configurações */}
                {areasRodape.length > 0 && (
                    <>
                        <Divider />
                        <List sx={{ px: 1.25, py: 1, flexShrink: 0 }}>
                            {areasRodape.map((area) => {
                                const ativo = itemMenuAtivo(area, location.pathname, location.search);
                                return (
                                    <ListItemButton
                                        key={area.id}
                                        component={Link}
                                        to={area.destinoDireto ?? "/configuracoes"}
                                        selected={ativo}
                                        aria-current={ativo ? "page" : undefined}
                                        onClick={aoNavegar}
                                        sx={estiloItemBase}
                                    >
                                        <ListItemIcon>{area.icone}</ListItemIcon>
                                        <ListItemText primary={area.titulo} />
                                    </ListItemButton>
                                );
                            })}
                        </List>
                    </>
                )}
            </Stack>
        );
    }

    // Mobile (< 600px): Drawer sob demanda + Bottom Navigation Bar de 56px (sem rail fixo de 72px)
    if (mobile) {
        const bottomValue =
            location.pathname === "/dashboard"
                ? "dashboard"
                : location.pathname.startsWith("/produtos")
                  ? "produtos"
                  : location.pathname.startsWith("/pdv")
                    ? "pdv"
                    : "menu";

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
                                borderColor: "divider",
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
                            value="produtos"
                            label="Produtos"
                            icon={<Inventory2RoundedIcon sx={{ fontSize: 20 }} />}
                            component={Link}
                            to="/produtos"
                        />
                        <BottomNavigationAction
                            value="menu"
                            label="Menu"
                            icon={<MenuRoundedIcon sx={{ fontSize: 20 }} />}
                            onClick={aoAbrirMobile}
                        />
                    </BottomNavigation>
                </Paper>
            </>
        );
    }

    const larguraAtual = expandida ? layoutTokens.sidebar.expandida : layoutTokens.sidebar.recolhida;

    return (
        <Box
            component="nav"
            aria-label="Menu principal"
            sx={{
                width: larguraAtual,
                flexShrink: 0,
                position: "sticky",
                top: 0,
                height: "100dvh",
                borderRight: "1px solid",
                borderColor: "divider",
                bgcolor: tokens.bg.sidebar,
                transition: "width 160ms ease",
                "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                overflow: "hidden",
            }}
        >
            {expandida ? (
                renderizarArvoreCompleta()
            ) : (
                <Stack sx={{ height: "100%", alignItems: "center" }}>
                    <Stack
                        sx={{
                            height: layoutTokens.header.altura,
                            width: "100%",
                            alignItems: "center",
                            justifyContent: "center",
                            borderBottom: "1px solid",
                            borderColor: "divider",
                            flexShrink: 0,
                        }}
                    >
                        <Tooltip title="Expandir menu" placement="right">
                            <IconButton
                                aria-label="Expandir menu"
                                size="small"
                                onClick={alternarExpandida}
                                sx={{ color: "text.secondary" }}
                            >
                                <ChevronRightRoundedIcon fontSize="small" />
                            </IconButton>
                        </Tooltip>
                    </Stack>

                    <Box sx={{ py: 1.25 }}>
                        <Tooltip title="Abrir PDV" placement="right">
                            <IconButton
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
                                }}
                            >
                                {rotaPdv.icone}
                            </IconButton>
                        </Tooltip>
                    </Box>

                    <Divider flexItem sx={{ mx: 1.25 }} />

                    <Stack
                        sx={{
                            flex: 1,
                            minHeight: 0,
                            overflowY: "auto",
                            py: 1,
                            gap: 0.75,
                            alignItems: "center",
                            width: "100%",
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
                                                width: 40,
                                                height: 40,
                                                borderRadius: `${layoutTokens.radius.button}px`,
                                                bgcolor: ativo ? tokens.action.selected : "transparent",
                                                color: ativo
                                                    ? theme.palette.mode === "dark"
                                                        ? tokens.primary.main
                                                        : tokens.primary.dark
                                                    : "text.secondary",
                                            }}
                                        >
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
                                        onClick={(event) =>
                                            setPopoverGrupo(aberto ? null : { anchor: event.currentTarget, area })
                                        }
                                        sx={{
                                            width: 40,
                                            height: 40,
                                            borderRadius: `${layoutTokens.radius.button}px`,
                                            bgcolor: ativo || aberto ? tokens.action.selected : "transparent",
                                            color:
                                                ativo || aberto
                                                    ? theme.palette.mode === "dark"
                                                        ? tokens.primary.main
                                                        : tokens.primary.dark
                                                    : "text.secondary",
                                        }}
                                    >
                                        {area.icone}
                                    </IconButton>
                                </Tooltip>
                            );
                        })}
                    </Stack>

                    <Divider flexItem sx={{ mx: 1.25 }} />

                    <Stack sx={{ py: 1, alignItems: "center" }}>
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
                                            width: 40,
                                            height: 40,
                                            borderRadius: `${layoutTokens.radius.button}px`,
                                            bgcolor: ativo ? tokens.action.selected : "transparent",
                                            color: ativo
                                                ? theme.palette.mode === "dark"
                                                    ? tokens.primary.main
                                                    : tokens.primary.dark
                                                : "text.secondary",
                                        }}
                                    >
                                        {area.icone}
                                    </IconButton>
                                </Tooltip>
                            );
                        })}
                    </Stack>

                    <Popover
                        open={Boolean(popoverGrupo)}
                        anchorEl={popoverGrupo?.anchor ?? null}
                        onClose={fecharPopover}
                        anchorOrigin={{ vertical: "top", horizontal: "right" }}
                        transformOrigin={{ vertical: "top", horizontal: "left" }}
                        slotProps={{
                            paper: {
                                sx: { ml: 1, minWidth: 210, p: 0.75 },
                            },
                        }}
                    >
                        {popoverGrupo && (
                            <Box>
                                <Typography
                                    sx={{
                                        px: 1.25,
                                        py: 0.75,
                                        fontSize: "12px",
                                        fontWeight: 700,
                                        color: "text.secondary",
                                    }}
                                >
                                    {popoverGrupo.area.titulo}
                                </Typography>
                                <List disablePadding sx={{ display: "flex", flexDirection: "column", gap: 0.25 }}>
                                    {popoverGrupo.area.filhos.map((item) => {
                                        const subAtivo = itemMenuAtivo(item, location.pathname, location.search);
                                        return (
                                            <ListItemButton
                                                key={item.id}
                                                component={Link}
                                                to={obterCaminhoDaRota(item.rota)}
                                                selected={subAtivo}
                                                aria-current={subAtivo ? "page" : undefined}
                                                onClick={fecharPopover}
                                                sx={{ ...estiloItemBase, minHeight: 34, px: 1.25 }}
                                            >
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
    );
}
