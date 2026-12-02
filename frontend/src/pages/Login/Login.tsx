import { type FormEvent, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import ArrowForwardRoundedIcon from "@mui/icons-material/ArrowForwardRounded";
import BadgeRoundedIcon from "@mui/icons-material/BadgeRounded";
import CheckCircleOutlineRoundedIcon from "@mui/icons-material/CheckCircleOutlineRounded";
import CloudDoneOutlinedIcon from "@mui/icons-material/CloudDoneOutlined";
import DarkModeRoundedIcon from "@mui/icons-material/DarkModeRounded";
import LightModeRoundedIcon from "@mui/icons-material/LightModeRounded";
import LockRoundedIcon from "@mui/icons-material/LockRounded";
import VerifiedUserOutlinedIcon from "@mui/icons-material/VerifiedUserOutlined";
import VisibilityOffRoundedIcon from "@mui/icons-material/VisibilityOffRounded";
import VisibilityRoundedIcon from "@mui/icons-material/VisibilityRounded";
import {
    Alert,
    Box,
    Button,
    CircularProgress,
    Divider,
    IconButton,
    InputAdornment,
    Paper,
    Stack,
    TextField,
    Tooltip,
    Typography,
    useTheme,
} from "@mui/material";
import { realizarLogin } from "../../services/authService";
import { disponibilidadeRecuperacao } from "../../services/recuperacaoSenhaService";
import { useThemeMode } from "../../theme/ThemeModeContext";
import { obterTokensSemanticos, visualTokens } from "../../theme/tokens";
import { salvarSessao } from "../../utils/auth/sessao";
import { formatarCPF } from "../../utils/masks/cpfMask";
import { validarCPF } from "../../utils/validators/cpfValidator";

const pilares = [
    "PDV rápido por leitor de código de barras e atalhos",
    "Controle de estoque, saldo mínimo e entradas de mercadoria",
    "Caixa operacional, contas a pagar, receber e recebimentos de cartão",
    "Gestão multiusuário com rastreabilidade da operação diária",
];

function SimboloNovexa({ tamanho = 36 }: { tamanho?: number }) {
    return (
        <Box
            role="img"
            aria-label="Símbolo N Novexa"
            sx={{
                width: tamanho,
                height: tamanho,
                flex: `0 0 ${tamanho}px`,
                borderRadius: "8px",
                bgcolor: "primary.main",
                display: "grid",
                placeItems: "center",
                color: "primary.contrastText",
                fontWeight: 800,
                fontSize: Math.round(tamanho * 0.56),
                lineHeight: 1,
                userSelect: "none",
            }}
        >
            N
        </Box>
    );
}

function Marca({ clara = false }: { clara?: boolean }) {
    return (
        <Stack direction="row" spacing={1.5} sx={{ alignItems: "center" }}>
            <SimboloNovexa tamanho={38} />
            <Box>
                <Typography
                    component="span"
                    sx={{
                        display: "block",
                        fontSize: "20px",
                        fontWeight: 800,
                        lineHeight: 1.1,
                        color: clara ? "#F1F5F9" : "text.primary",
                    }}
                >
                    NOVEXA
                </Typography>
                <Typography
                    component="span"
                    sx={{
                        display: "block",
                        mt: 0.25,
                        fontSize: "11px",
                        fontWeight: 600,
                        color: clara ? "#7AD8C4" : "primary.main",
                    }}
                >
                    ERP &amp; PDV
                </Typography>
            </Box>
        </Stack>
    );
}

function Login() {
    const navigate = useNavigate();
    const theme = useTheme();
    const { setChoice } = useThemeMode();
    const dark = theme.palette.mode === "dark";
    const tokens = obterTokensSemanticos(theme.palette.mode);

    const [cpf, setCpf] = useState("");
    const [senha, setSenha] = useState("");
    const [erroCPF, setErroCPF] = useState("");
    const [erroLogin, setErroLogin] = useState(() =>
        new URLSearchParams(window.location.search).get("sessao") === "expirada"
            ? "Sua sessão expirou. Entre novamente para continuar; o rascunho do PDV foi preservado neste navegador."
            : ""
    );
    const [carregando, setCarregando] = useState(false);
    const [mostrarSenha, setMostrarSenha] = useState(false);
    const [recuperacaoHabilitada, setRecuperacaoHabilitada] = useState(false);

    useEffect(() => {
        const controller = new AbortController();
        disponibilidadeRecuperacao(controller.signal).then(setRecuperacaoHabilitada).catch(() => {});
        return () => controller.abort();
    }, []);

    async function handleLogin(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        if (carregando) return;
        if (!validarCPF(cpf)) {
            setErroCPF("Informe um CPF válido.");
            return;
        }
        if (!senha.trim()) {
            setErroLogin("Informe sua senha.");
            return;
        }
        setErroCPF("");
        setErroLogin("");
        setCarregando(true);
        try {
            const dados = await realizarLogin({ cpf: cpf.replace(/\D/g, ""), senha });
            salvarSessao({
                id: dados.id,
                nomeUsuario: dados.nomeUsuario,
                cpf: dados.cpf,
                email: dados.email,
                perfil: dados.perfil,
                empresa: dados.empresa,
                token: dados.token,
                autenticadoEm: new Date().toISOString(),
            });
            navigate("/dashboard", { replace: true });
        } catch (erro) {
            const mensagem = erro instanceof Error ? erro.message : "Não foi possível entrar.";
            setErroLogin(mensagem);
        } finally {
            setCarregando(false);
        }
    }

    function alternarTema() {
        setChoice(dark ? "light" : "dark");
    }

    return (
        <Box
            sx={{
                display: "grid",
                gridTemplateColumns: { xs: "minmax(0, 1fr)", md: "minmax(0, 1.05fr) minmax(0, 1fr)" },
                minHeight: "100dvh",
                bgcolor: "background.default",
            }}
        >
            {/* Painel institucional: visível apenas em desktop/tablet largo (>= 900px) para evitar rolagem no mobile */}
            <Box
                component="aside"
                aria-label="Sobre o Novexa ERP e PDV"
                sx={{
                    display: { xs: "none", md: "flex" },
                    flexDirection: "column",
                    justifyContent: "space-between",
                    gap: 4,
                    p: { md: 5, lg: 7 },
                    bgcolor: "#0F1D2E",
                    color: "#E8EFF7",
                    borderRight: "1px solid",
                    borderColor: dark ? tokens.border.subtle : "#1E3048",
                }}
            >
                <Marca clara />

                <Box sx={{ maxWidth: 460 }}>
                    <Typography
                        component="p"
                        sx={{
                            fontSize: { md: "30px", lg: "34px" },
                            fontWeight: 700,
                            lineHeight: 1.2,
                            color: "#F8FAFC",
                        }}
                    >
                        Gestão simples no balcão e controle real do seu caixa.
                    </Typography>

                    <Typography
                        sx={{
                            mt: 2,
                            fontSize: "15px",
                            lineHeight: 1.6,
                            color: "#B4C4D6",
                        }}
                    >
                        Operação diária integrada para mercearias, conveniências, padarias e pequenos comércios.
                    </Typography>

                    <Stack component="ul" spacing={1.5} sx={{ mt: 4, p: 0, m: 0, listStyle: "none" }}>
                        {pilares.map((texto) => (
                            <Stack key={texto} component="li" direction="row" spacing={1.25} sx={{ alignItems: "flex-start" }}>
                                <CheckCircleOutlineRoundedIcon
                                    aria-hidden="true"
                                    sx={{ fontSize: 19, color: "#4DD0B5", mt: "2px", flexShrink: 0 }}
                                />
                                <Typography sx={{ fontSize: "14px", lineHeight: 1.5, color: "#DCE6F2" }}>
                                    {texto}
                                </Typography>
                            </Stack>
                        ))}
                    </Stack>
                </Box>

                <Stack direction="row" spacing={3} sx={{ color: "#9CB1C9", fontSize: "12.5px", flexWrap: "wrap" }}>
                    <Stack direction="row" spacing={0.75} sx={{ alignItems: "center" }}>
                        <VerifiedUserOutlinedIcon aria-hidden="true" sx={{ fontSize: 16, color: "#4DD0B5" }} />
                        <span>Ambiente seguro</span>
                    </Stack>
                    <Stack direction="row" spacing={0.75} sx={{ alignItems: "center" }}>
                        <CloudDoneOutlinedIcon aria-hidden="true" sx={{ fontSize: 16, color: "#4DD0B5" }} />
                        <span>Dados em nuvem</span>
                    </Stack>
                </Stack>
            </Box>

            {/* Área de acesso */}
            <Box
                component="main"
                sx={{
                    position: "relative",
                    display: "flex",
                    flexDirection: "column",
                    justifyContent: "center",
                    alignItems: "center",
                    minWidth: 0,
                    minHeight: "100dvh",
                    p: { xs: 2, sm: 4 },
                    bgcolor: "background.default",
                }}
            >
                <Box sx={{ position: "absolute", top: 16, right: 16 }}>
                    <Tooltip title={dark ? "Alternar para tema claro" : "Alternar para tema escuro"}>
                        <IconButton
                            aria-label={dark ? "Alternar para tema claro" : "Alternar para tema escuro"}
                            onClick={alternarTema}
                            size="small"
                            sx={{
                                color: "text.secondary",
                                border: "1px solid",
                                borderColor: "divider",
                                bgcolor: "background.paper",
                            }}
                        >
                            {dark ? <LightModeRoundedIcon fontSize="small" /> : <DarkModeRoundedIcon fontSize="small" />}
                        </IconButton>
                    </Tooltip>
                </Box>

                <Paper
                    variant="outlined"
                    className="login-card"
                    sx={{
                        width: "100%",
                        maxWidth: 420,
                        p: { xs: 3, sm: 4 },
                        borderRadius: `${visualTokens.radius.dialog}px`,
                        borderColor: "divider",
                        bgcolor: "background.paper",
                        boxShadow: "none",
                    }}
                >
                    <Stack spacing={3}>
                        <Box sx={{ display: "flex", justifyContent: { xs: "center", md: "flex-start" } }}>
                            <Marca />
                        </Box>

                        <Box sx={{ textAlign: { xs: "center", md: "left" } }}>
                            <Typography
                                component="h1"
                                sx={{
                                    fontSize: "24px",
                                    fontWeight: 700,
                                    lineHeight: 1.25,
                                    color: "text.primary",
                                }}
                            >
                                Acesso ao sistema
                            </Typography>
                            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                                Entre com seu CPF e senha para iniciar a operação.
                            </Typography>
                        </Box>

                        <Box component="form" onSubmit={handleLogin} noValidate>
                            <Stack spacing={2.25}>
                                {erroLogin && (
                                    <Alert severity="error" role="alert">
                                        {erroLogin}
                                    </Alert>
                                )}

                                <Box>
                                    <Typography
                                        component="label"
                                        htmlFor="login-cpf"
                                        sx={{
                                            display: "block",
                                            mb: 0.75,
                                            fontSize: "13px",
                                            fontWeight: 600,
                                            color: "text.primary",
                                        }}
                                    >
                                        CPF
                                    </Typography>
                                    <TextField
                                        id="login-cpf"
                                        fullWidth
                                        autoFocus
                                        autoComplete="username"
                                        placeholder="000.000.000-00"
                                        value={cpf}
                                        error={Boolean(erroCPF)}
                                        helperText={erroCPF}
                                        onChange={(evento) => {
                                            setCpf(formatarCPF(evento.target.value));
                                            setErroCPF("");
                                            setErroLogin("");
                                        }}
                                        slotProps={{
                                            htmlInput: { "aria-label": "CPF", inputMode: "numeric" },
                                            input: {
                                                startAdornment: (
                                                    <InputAdornment position="start">
                                                        <BadgeRoundedIcon sx={{ fontSize: 19, color: "text.secondary" }} />
                                                    </InputAdornment>
                                                ),
                                            },
                                        }}
                                    />
                                </Box>

                                <Box>
                                    <Stack
                                        direction="row"
                                        sx={{ justifyContent: "space-between", alignItems: "baseline", mb: 0.75, gap: 1 }}
                                    >
                                        <Typography
                                            component="label"
                                            htmlFor="login-password"
                                            sx={{
                                                fontSize: "13px",
                                                fontWeight: 600,
                                                color: "text.primary",
                                            }}
                                        >
                                            Senha
                                        </Typography>
                                        {recuperacaoHabilitada && (
                                            <Button
                                                variant="text"
                                                size="small"
                                                onClick={() => navigate("/recuperar-senha")}
                                                sx={{ minHeight: 28, px: 0.5, fontSize: "12px", fontWeight: 600 }}
                                            >
                                                Esqueci minha senha
                                            </Button>
                                        )}
                                    </Stack>
                                    <TextField
                                        id="login-password"
                                        fullWidth
                                        autoComplete="current-password"
                                        placeholder="Digite sua senha"
                                        type={mostrarSenha ? "text" : "password"}
                                        value={senha}
                                        onChange={(evento) => {
                                            setSenha(evento.target.value);
                                            setErroLogin("");
                                        }}
                                        slotProps={{
                                            htmlInput: { "aria-label": "Senha" },
                                            input: {
                                                startAdornment: (
                                                    <InputAdornment position="start">
                                                        <LockRoundedIcon sx={{ fontSize: 19, color: "text.secondary" }} />
                                                    </InputAdornment>
                                                ),
                                                endAdornment: (
                                                    <InputAdornment position="end">
                                                        <IconButton
                                                            edge="end"
                                                            size="small"
                                                            aria-label={mostrarSenha ? "Ocultar senha" : "Mostrar senha"}
                                                            onClick={() => setMostrarSenha((atual) => !atual)}
                                                        >
                                                            {mostrarSenha ? (
                                                                <VisibilityOffRoundedIcon fontSize="small" />
                                                            ) : (
                                                                <VisibilityRoundedIcon fontSize="small" />
                                                            )}
                                                        </IconButton>
                                                    </InputAdornment>
                                                ),
                                            },
                                        }}
                                    />
                                </Box>

                                <Button
                                    fullWidth
                                    type="submit"
                                    variant="contained"
                                    color="primary"
                                    disabled={carregando}
                                    endIcon={
                                        carregando ? (
                                            <CircularProgress size={16} color="inherit" />
                                        ) : (
                                            <ArrowForwardRoundedIcon fontSize="small" />
                                        )
                                    }
                                    className="login-submit"
                                    sx={{ minHeight: 44, fontSize: "15px", mt: 0.5 }}
                                >
                                    {carregando ? "Entrando…" : "Acessar"}
                                </Button>
                            </Stack>
                        </Box>

                        <Divider />

                        <Stack spacing={0.5} sx={{ textAlign: "center" }}>
                            <Typography variant="caption" color="text.secondary">
                                {!recuperacaoHabilitada
                                    ? "Precisa redefinir o acesso? Fale com o administrador da sua loja."
                                    : "Novexa ERP · Gestão para pequenos negócios"}
                            </Typography>
                        </Stack>
                    </Stack>
                </Paper>
            </Box>
        </Box>
    );
}

export default Login;
