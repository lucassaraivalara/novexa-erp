import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import CheckRoundedIcon from "@mui/icons-material/CheckRounded";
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
    ListItemIcon,
    ListItemText,
    Menu,
    MenuItem,
    Stack,
    Toolbar,
    Tooltip,
    Typography,
    useTheme,
} from "@mui/material";
import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ehRotaConfiguracao, obterBreadcrumbDaPagina } from "../../routes/navigation";
import { useThemeMode, type ThemeChoice } from "../../theme/ThemeModeContext";
import { obterTokensSemanticos } from "../../theme/tokens";
import { obterSessao, removerSessao } from "../../utils/auth/sessao";
import { layoutTokens } from "./layoutTokens";

interface AppHeaderProps {
    aoAbrirMenuMobile?: () => void;
}

const opcoesTema: { value: ThemeChoice; label: string; icone: typeof LightModeRoundedIcon }[] = [
    { value: "light", label: "Tema claro", icone: LightModeRoundedIcon },
    { value: "dark", label: "Tema escuro", icone: DarkModeRoundedIcon },
    { value: "auto", label: "Tema automático", icone: SettingsBrightnessRoundedIcon },
];

function AppHeader({ aoAbrirMenuMobile }: AppHeaderProps) {
    const location = useLocation();
    const navigate = useNavigate();
    const theme = useTheme();
    const tokens = obterTokensSemanticos(theme.palette.mode);
    const { choice, setChoice } = useThemeMode();

    const sessao = obterSessao();
    const [logomarcaComErro, setLogomarcaComErro] = useState(false);
    const [menuTemaAnchor, setMenuTemaAnchor] = useState<HTMLElement | null>(null);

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

    const IconeTemaAtual =
        choice === "auto"
            ? SettingsBrightnessRoundedIcon
            : theme.palette.mode === "dark"
              ? DarkModeRoundedIcon
              : LightModeRoundedIcon;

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
                    gap: { xs: 1, sm: 1.25 },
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

                {/* Contexto da empresa, usuário, tema e sair */}
                <Box
                    sx={{
                        display: "flex",
                        alignItems: "center",
                        gap: { xs: 0.5, sm: 1 },
                        flexShrink: 0,
                    }}
                >
                    <Box
                        sx={{
                            display: { xs: "none", md: "flex" },
                            alignItems: "center",
                            gap: 1,
                            maxWidth: 280,
                            minWidth: 0,
                        }}
                    >
                        {mostrarLogomarca && logomarcaEmpresa && (
                            <Box
                                component="img"
                                src={logomarcaEmpresa}
                                alt={nomeEmpresa}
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
                        <Box sx={{ minWidth: 0, maxWidth: 220, textAlign: "right" }}>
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

                    <Tooltip title="Aparência (tema)">
                        <IconButton
                            aria-label="Aparência (tema)"
                            aria-haspopup="menu"
                            aria-expanded={Boolean(menuTemaAnchor)}
                            onClick={(event) => setMenuTemaAnchor(event.currentTarget)}
                            size="small"
                            sx={{ color: "text.secondary" }}
                        >
                            <IconeTemaAtual fontSize="small" />
                        </IconButton>
                    </Tooltip>

                    <Menu
                        anchorEl={menuTemaAnchor}
                        open={Boolean(menuTemaAnchor)}
                        onClose={() => setMenuTemaAnchor(null)}
                        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
                        transformOrigin={{ vertical: "top", horizontal: "right" }}
                    >
                        {opcoesTema.map(({ value, label, icone: Icone }) => (
                            <MenuItem
                                key={value}
                                selected={choice === value}
                                onClick={() => {
                                    setChoice(value);
                                    setMenuTemaAnchor(null);
                                }}
                                sx={{ minWidth: 170, fontSize: "13.5px" }}
                            >
                                <ListItemIcon>
                                    <Icone fontSize="small" />
                                </ListItemIcon>
                                <ListItemText primary={label} />
                                {choice === value && (
                                    <CheckRoundedIcon fontSize="small" sx={{ ml: 1, color: "primary.main" }} />
                                )}
                            </MenuItem>
                        ))}
                    </Menu>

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
