import { useEffect, useState, type FormEvent } from "react";
import { Link as RouterLink } from "react-router-dom";
import { Alert, Box, Button, CircularProgress, Paper, Stack, TextField, Typography } from "@mui/material";
import { confirmarRecuperacao, disponibilidadeRecuperacao, erroRecuperacao, solicitarRecuperacao } from "../../services/recuperacaoSenhaService";
import { novaSenhaValida, orientacaoSenha } from "../../utils/politicaSenha";
import { validarCPF } from "../../utils/validators/cpfValidator";
import { formatarCPF } from "../../utils/masks/cpfMask";

export default function RecuperacaoSenha() {
    const redefinir = window.location.pathname === "/redefinir-senha";
    const [habilitada, setHabilitada] = useState<boolean | null>(null);
    const [token, setToken] = useState(() => new URLSearchParams(window.location.hash.slice(1)).get("token") ?? "");
    const [cpf, setCpf] = useState("");
    const [email, setEmail] = useState("");
    const [senha, setSenha] = useState("");
    const [confirmacao, setConfirmacao] = useState("");
    const [erro, setErro] = useState("");
    const [mensagem, setMensagem] = useState("");
    const [enviando, setEnviando] = useState(false);
    useEffect(() => {
        if (window.location.hash) {
            window.history.replaceState(null, "", window.location.pathname);
        }
        const controller = new AbortController();
        disponibilidadeRecuperacao(controller.signal).then(setHabilitada).catch(() => { if (!controller.signal.aborted) setHabilitada(false); });
        return () => controller.abort();
    }, []);
    async function enviar(evento: FormEvent) {
        evento.preventDefault();
        if (enviando || !habilitada) return;
        if (redefinir && (!novaSenhaValida(senha) || senha !== confirmacao)) { setErro("Confira os requisitos e a confirmação da nova senha."); return; }
        if (!redefinir && !validarCPF(cpf)) { setErro("Informe um CPF válido."); return; }
        setEnviando(true); setErro("");
        try {
            setMensagem(redefinir ? await confirmarRecuperacao(token, senha) : await solicitarRecuperacao(cpf.replace(/\D/g, ""), email.trim()));
            if (redefinir) { setToken(""); setSenha(""); setConfirmacao(""); }
        } catch (e) { setErro(erroRecuperacao(e)); }
        finally { setEnviando(false); }
    }
    return <Box sx={{ minHeight: "100dvh", display: "grid", placeItems: "center", p: 2, bgcolor: "background.default" }}>
        <Paper variant="outlined" sx={{ p: { xs: 2.5, sm: 4 }, width: "100%", maxWidth: 460 }}>
            <Stack component="form" onSubmit={enviar} spacing={2.5}>
                <Typography variant="h5" component="h1" sx={{ fontWeight: 700 }}>{redefinir ? "Definir nova senha" : "Recuperar acesso"}</Typography>
                {habilitada === null ? <CircularProgress aria-label="Consultando disponibilidade" /> : !habilitada ? <Alert severity="info">Recuperação por e-mail indisponível neste ambiente. Procure o administrador da sua empresa.</Alert> : <>
                    {erro && <Alert severity="error">{erro}</Alert>}
                    {mensagem ? <Alert severity="success">{mensagem}</Alert> : redefinir ? !token ? <Alert severity="warning">Link ausente. Solicite um novo link de recuperação.</Alert> : <>
                        <TextField label="Nova senha" type="password" autoComplete="new-password" required value={senha} onChange={e => setSenha(e.target.value)} helperText={orientacaoSenha} />
                        <TextField label="Confirmar nova senha" type="password" autoComplete="new-password" required value={confirmacao} onChange={e => setConfirmacao(e.target.value)} />
                    </> : <>
                        <Typography variant="body2" color="text.secondary">Informe seu CPF e o e-mail cadastrado no Novexa.</Typography>
                        <TextField label="CPF" autoComplete="username" required value={cpf} onChange={e => setCpf(formatarCPF(e.target.value))} slotProps={{ htmlInput: { inputMode: "numeric" } }} />
                        <TextField label="E-mail cadastrado" type="email" autoComplete="email" required value={email} onChange={e => setEmail(e.target.value)} slotProps={{ htmlInput: { maxLength: 255 } }} />
                    </>}
                    {!mensagem && (!redefinir || token) && <Button type="submit" variant="contained" disabled={enviando}>{enviando ? "Aguarde…" : redefinir ? "Redefinir senha" : "Enviar instruções"}</Button>}
                </>}
                {redefinir && <Button component={RouterLink} to="/recuperar-senha">Solicitar outro link</Button>}
                <Button component={RouterLink} to="/login">Voltar ao login</Button>
            </Stack>
        </Paper>
    </Box>;
}
