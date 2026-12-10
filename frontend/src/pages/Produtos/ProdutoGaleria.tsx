import { useEffect, useState, type ChangeEvent } from "react";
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
    LinearProgress,
    Paper,
    Snackbar,
    Stack,
    Tooltip,
    Typography,
} from "@mui/material";
import AddPhotoAlternateRoundedIcon from "@mui/icons-material/AddPhotoAlternateRounded";
import DeleteOutlineRoundedIcon from "@mui/icons-material/DeleteOutlineRounded";
import ImageOutlinedIcon from "@mui/icons-material/ImageOutlined";
import KeyboardArrowDownRoundedIcon from "@mui/icons-material/KeyboardArrowDownRounded";
import KeyboardArrowUpRoundedIcon from "@mui/icons-material/KeyboardArrowUpRounded";
import RefreshRoundedIcon from "@mui/icons-material/RefreshRounded";
import StarRoundedIcon from "@mui/icons-material/StarRounded";
import SwapHorizRoundedIcon from "@mui/icons-material/SwapHorizRounded";
import ZoomInRoundedIcon from "@mui/icons-material/ZoomInRounded";
import {
    adicionarImagemGaleriaProduto,
    consultarGaleriaImagensProduto,
    definirImagemPrincipalGaleria,
    moverImagemComplementarGaleria,
    obterMensagemFalhaUploadImagem,
    removerImagemGaleria,
    substituirImagemGaleriaProduto,
    validarArquivoImagem,
    type ProdutoGaleria,
    type ProdutoGaleriaImagem,
} from "../../services/produtoService";

type UploadPendente = {
    id: string;
    arquivo: File;
    erro: string;
    percentual: number;
};

type Substituicao = {
    imagemId: string;
    arquivo: File;
    erro: string;
    percentual: number;
};

export default function ProdutoGaleria({ produtoId }: { produtoId: number }) {
    const [galeria, setGaleria] = useState<ProdutoGaleria | null>(null);
    const [carregando, setCarregando] = useState(true);
    const [erroCarregamento, setErroCarregamento] = useState("");
    const [erroOperacao, setErroOperacao] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [pendentes, setPendentes] = useState<UploadPendente[]>([]);
    const [substituicao, setSubstituicao] = useState<Substituicao | null>(null);
    const [ocupado, setOcupado] = useState(false);
    const [removerAlvo, setRemoverAlvo] = useState<ProdutoGaleriaImagem | null>(null);
    const [visualizar, setVisualizar] = useState<ProdutoGaleriaImagem | null>(null);
    const [feedback, setFeedback] = useState("");

    useEffect(() => {
        let ativo = true;
        setCarregando(true);
        setErroCarregamento("");
        void consultarGaleriaImagensProduto(produtoId)
            .then(resposta => { if (ativo) setGaleria(resposta); })
            .catch(erro => {
                if (ativo) setErroCarregamento(obterMensagemFalhaUploadImagem(erro, "Não foi possível carregar as imagens."));
            })
            .finally(() => { if (ativo) setCarregando(false); });
        return () => { ativo = false; };
    }, [produtoId, tentativa]);

    function validarEPreparar(arquivo: File): UploadPendente {
        return {
            id: `${Date.now()}-${Math.random().toString(36).slice(2)}`,
            arquivo,
            erro: validarArquivoImagem(arquivo) ?? "",
            percentual: 0,
        };
    }

    async function enviarPendentes(itens: UploadPendente[]) {
        setOcupado(true);
        setErroOperacao("");
        for (const item of itens) {
            if (item.erro) continue;
            setPendentes(atuais => atuais.map(atual => atual.id === item.id
                ? { ...atual, erro: "", percentual: 0 }
                : atual));
            try {
                const resposta = await adicionarImagemGaleriaProduto(produtoId, item.arquivo, percentual => {
                    setPendentes(atuais => atuais.map(atual => atual.id === item.id ? { ...atual, percentual } : atual));
                });
                setGaleria(resposta);
                setPendentes(atuais => atuais.filter(atual => atual.id !== item.id));
            } catch (erro) {
                try { setGaleria(await consultarGaleriaImagensProduto(produtoId)); } catch { /* Mantém a última resposta válida. */ }
                setPendentes(atuais => atuais.map(atual => atual.id === item.id
                    ? { ...atual, erro: obterMensagemFalhaUploadImagem(erro, "Não foi possível enviar esta imagem.") }
                    : atual));
            }
        }
        setOcupado(false);
    }

    function selecionarNovas(evento: ChangeEvent<HTMLInputElement>) {
        const input = evento.currentTarget;
        const arquivos = Array.from(input.files ?? []);
        input.value = "";
        if (!arquivos.length || !galeria || ocupado) return;

        const vagas = Math.max(0, 3 - galeria.total - pendentes.length);
        const escolhidos = arquivos.slice(0, vagas).map(validarEPreparar);
        const itens = [...escolhidos.filter(item => !item.erro)];
        setPendentes(atuais => [...atuais, ...escolhidos]);
        if (arquivos.length > vagas) {
            setErroOperacao("O produto pode ter até três imagens. Remova ou conclua uma imagem pendente para liberar espaço.");
        } else {
            setErroOperacao("");
        }
        if (itens.length) void enviarPendentes(itens);
    }

    async function tentarNovamente(item: UploadPendente) {
        if (ocupado) return;
        await enviarPendentes([{ ...item, erro: "" }]);
    }

    async function substituir(imagemId: string, arquivo: File) {
        const erro = validarArquivoImagem(arquivo);
        if (erro) {
            setSubstituicao({ imagemId, arquivo, erro, percentual: 0 });
            return;
        }
        setOcupado(true);
        setErroOperacao("");
        setSubstituicao({ imagemId, arquivo, erro: "", percentual: 0 });
        try {
            setGaleria(await substituirImagemGaleriaProduto(produtoId, imagemId, arquivo, percentual => {
                setSubstituicao(atuais => atuais?.imagemId === imagemId ? { ...atuais, percentual } : atuais);
            }));
            setSubstituicao(null);
            setFeedback("Imagem substituída.");
        } catch (erroEnvio) {
            try { setGaleria(await consultarGaleriaImagensProduto(produtoId)); } catch { /* Mantém a última resposta válida. */ }
            setSubstituicao({
                imagemId,
                arquivo,
                erro: obterMensagemFalhaUploadImagem(erroEnvio, "Não foi possível substituir esta imagem."),
                percentual: 0,
            });
        } finally {
            setOcupado(false);
        }
    }

    function selecionarSubstituta(imagemId: string, evento: ChangeEvent<HTMLInputElement>) {
        const input = evento.currentTarget;
        const arquivo = input.files?.[0];
        input.value = "";
        if (arquivo && !ocupado) void substituir(imagemId, arquivo);
    }

    async function alterarGaleria(acao: () => Promise<ProdutoGaleria>, sucesso?: string) {
        if (ocupado) return;
        setOcupado(true);
        setErroOperacao("");
        try {
            setGaleria(await acao());
            if (sucesso) setFeedback(sucesso);
        } catch (erro) {
            setErroOperacao(obterMensagemFalhaUploadImagem(erro, "Não foi possível atualizar as imagens."));
        } finally {
            setOcupado(false);
        }
    }

    async function confirmarRemocao() {
        if (!removerAlvo) return;
        const eraPrincipal = removerAlvo.principal;
        setRemoverAlvo(null);
        await alterarGaleria(
            () => removerImagemGaleria(produtoId, removerAlvo.id),
            eraPrincipal && galeria && galeria.total > 1
                ? "Imagem removida. A primeira complementar agora é a principal."
                : "Imagem removida.",
        );
    }

    const imagens = galeria?.imagens ?? [];
    const principal = imagens.find(imagem => imagem.principal) ?? null;
    const complementares = imagens.filter(imagem => !imagem.principal);
    const podeAdicionar = Boolean(galeria && galeria.total + pendentes.length < 3);

    if (carregando) {
        return <Stack spacing={1} sx={{ minWidth: 0, alignItems: "center", py: 2 }} role="status">
            <CircularProgress size={24} />
            <Typography variant="caption" color="text.secondary">Carregando imagens…</Typography>
        </Stack>;
    }

    if (erroCarregamento) {
        return <Stack spacing={1} sx={{ minWidth: 0 }}>
            <Typography variant="subtitle2">Imagens do produto</Typography>
            <Alert severity="error" action={<Button type="button" color="inherit" size="small" onClick={() => setTentativa(n => n + 1)}>Tentar novamente</Button>}>
                {erroCarregamento}
            </Alert>
        </Stack>;
    }

    return <Stack spacing={1.25} sx={{ minWidth: 0 }}>
        <Stack direction="row" sx={{ alignItems: "center", justifyContent: "space-between", gap: 1 }}>
            <Typography variant="subtitle2">Imagens do produto</Typography>
            <Chip size="small" variant="outlined" label={`${galeria?.total ?? 0} de 3`} aria-label={`${galeria?.total ?? 0} de 3 imagens`} />
        </Stack>

        <Paper variant="outlined" sx={{ p: 1, minWidth: 0, borderColor: "divider" }}>
            {principal ? <Stack spacing={1}>
                <Box sx={{ position: "relative", width: "100%", maxWidth: { xs: 260, md: "none" }, alignSelf: "center",
                    aspectRatio: "1 / 1", overflow: "hidden", borderRadius: 1.5, bgcolor: "action.hover" }}>
                    <Box component="img" src={principal.url} alt="Imagem principal do produto" onClick={() => setVisualizar(principal)}
                        sx={{ width: "100%", height: "100%", objectFit: "contain", cursor: "zoom-in" }} />
                    <Chip icon={<StarRoundedIcon />} label="Principal" size="small" color="primary"
                        sx={{ position: "absolute", top: 8, left: 8, pointerEvents: "none" }} />
                    <Tooltip title="Visualizar imagem">
                        <IconButton type="button" aria-label="Visualizar imagem principal" onClick={() => setVisualizar(principal)}
                            sx={{ position: "absolute", right: 6, bottom: 6, bgcolor: "background.paper", "&:hover": { bgcolor: "action.selected" } }}>
                            <ZoomInRoundedIcon />
                        </IconButton>
                    </Tooltip>
                </Box>
                <Stack direction="row" spacing={0.5} sx={{ justifyContent: "space-between", alignItems: "center" }}>
                    <Button type="button" component="label" size="small" startIcon={<SwapHorizRoundedIcon />} disabled={ocupado} sx={{ minWidth: 0, px: 0.75 }}>
                        Substituir
                        <input hidden type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
                            onChange={evento => selecionarSubstituta(principal.id, evento)} />
                    </Button>
                    <Tooltip title="Remover imagem principal">
                        <span><IconButton type="button" aria-label="Remover imagem principal" color="error" disabled={ocupado}
                            onClick={() => setRemoverAlvo(principal)} size="small"><DeleteOutlineRoundedIcon fontSize="small" /></IconButton></span>
                    </Tooltip>
                </Stack>
                {substituicao?.imagemId === principal.id && <StatusSubstituicao item={substituicao} ocupado={ocupado}
                    onRetry={() => void substituir(principal.id, substituicao.arquivo)} onDismiss={() => setSubstituicao(null)} />}
            </Stack> : <Button type="button" component="label" fullWidth disabled={ocupado} aria-label="Adicionar primeira imagem do produto"
                sx={{ aspectRatio: "1 / 1", display: "flex", flexDirection: "column", gap: 1, border: "1px dashed", borderColor: "divider", borderRadius: 1.5,
                    color: "text.secondary", "&:hover": { borderColor: "primary.main", bgcolor: "action.hover" } }}>
                <ImageOutlinedIcon sx={{ fontSize: 34 }} />
                <Typography variant="caption">Adicionar imagem principal</Typography>
                <input hidden multiple type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp" onChange={selecionarNovas} />
            </Button>}

            {complementares.length > 0 && <Stack direction="row" spacing={1} sx={{ mt: 1, alignItems: "stretch" }}>
                {complementares.map((imagem, indice) => <Paper key={imagem.id} variant="outlined" sx={{ p: 0.5, flex: 1, minWidth: 0 }}>
                    <Box sx={{ position: "relative", aspectRatio: "1 / 1", overflow: "hidden", borderRadius: 1, bgcolor: "action.hover" }}>
                        <Box component="img" src={imagem.url} alt={`Imagem complementar ${indice + 1}`} onClick={() => setVisualizar(imagem)}
                            sx={{ width: "100%", height: "100%", objectFit: "contain", cursor: "zoom-in" }} />
                        <Tooltip title="Definir como principal">
                            <span><IconButton type="button" aria-label={`Definir imagem ${indice + 1} como principal`} size="small" disabled={ocupado}
                                onClick={() => void alterarGaleria(() => definirImagemPrincipalGaleria(produtoId, imagem.id))}
                                sx={{ position: "absolute", right: 2, top: 2, bgcolor: "background.paper", "&:hover": { bgcolor: "action.selected" } }}>
                                <StarRoundedIcon fontSize="small" /></IconButton></span>
                        </Tooltip>
                    </Box>
                    <Typography variant="caption" color="text.secondary" noWrap sx={{ display: "block", px: 0.5, pt: 0.5 }}>
                        Complementar {indice + 1}
                    </Typography>
                    <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "center" }}>
                        <Stack direction="row">
                            <Tooltip title="Mover para cima">
                                <span><IconButton type="button" aria-label={`Mover imagem complementar ${indice + 1} para cima`} size="small"
                                    disabled={ocupado || indice === 0} onClick={() => void alterarGaleria(() => moverImagemComplementarGaleria(produtoId, imagem.id, imagem.posicao - 1))}>
                                    <KeyboardArrowUpRoundedIcon fontSize="small" /></IconButton></span>
                            </Tooltip>
                            <Tooltip title="Mover para baixo">
                                <span><IconButton type="button" aria-label={`Mover imagem complementar ${indice + 1} para baixo`} size="small"
                                    disabled={ocupado || indice === complementares.length - 1} onClick={() => void alterarGaleria(() => moverImagemComplementarGaleria(produtoId, imagem.id, imagem.posicao + 1))}>
                                    <KeyboardArrowDownRoundedIcon fontSize="small" /></IconButton></span>
                            </Tooltip>
                        </Stack>
                        <Stack direction="row">
                            <Tooltip title="Substituir imagem">
                                <IconButton type="button" component="label" aria-label={`Substituir imagem complementar ${indice + 1}`} size="small" disabled={ocupado}>
                                    <SwapHorizRoundedIcon fontSize="small" />
                                    <input hidden type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
                                        onChange={evento => selecionarSubstituta(imagem.id, evento)} />
                                </IconButton>
                            </Tooltip>
                            <Tooltip title="Remover imagem">
                                <IconButton type="button" aria-label={`Remover imagem complementar ${indice + 1}`} color="error" size="small" disabled={ocupado}
                                    onClick={() => setRemoverAlvo(imagem)}><DeleteOutlineRoundedIcon fontSize="small" /></IconButton>
                            </Tooltip>
                        </Stack>
                    </Stack>
                    {substituicao?.imagemId === imagem.id && <StatusSubstituicao item={substituicao} ocupado={ocupado}
                        onRetry={() => void substituir(imagem.id, substituicao.arquivo)} onDismiss={() => setSubstituicao(null)} />}
                </Paper>)}
            </Stack>}

            {galeria && galeria.total > 0 && <Button type="button" component="label" size="small" startIcon={<AddPhotoAlternateRoundedIcon />}
                disabled={!podeAdicionar || ocupado} fullWidth sx={{ mt: 0.75, justifyContent: "flex-start", textTransform: "none" }}>
                Adicionar imagem
                <input hidden multiple type="file" accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp" onChange={selecionarNovas} />
            </Button>}
        </Paper>

        {erroOperacao && <Alert severity="error" onClose={() => setErroOperacao("")}>{erroOperacao}</Alert>}
        {pendentes.map(item => <Paper key={item.id} variant="outlined" sx={{ p: 1, minWidth: 0 }}>
            <Typography variant="caption" noWrap title={item.arquivo.name} sx={{ display: "block", fontWeight: 600 }}>{item.arquivo.name}</Typography>
            {item.erro ? <Stack spacing={0.5} sx={{ mt: 0.5 }}>
                <Typography variant="caption" color="error">{item.erro}</Typography>
                <Stack direction="row" spacing={0.5}>
                    <Button type="button" size="small" startIcon={<RefreshRoundedIcon />} disabled={ocupado} onClick={() => void tentarNovamente(item)}>Tentar novamente</Button>
                    <Button type="button" size="small" color="inherit" disabled={ocupado} onClick={() => setPendentes(atuais => atuais.filter(atual => atual.id !== item.id))}>Remover</Button>
                </Stack>
            </Stack> : <LinearProgress variant={item.percentual ? "determinate" : "indeterminate"} value={item.percentual} sx={{ mt: 0.75 }} aria-label={`Enviando ${item.arquivo.name}`} />}
        </Paper>)}

        <Typography variant="caption" color="text.secondary">JPG, JPEG ou PNG até 10 MB; WebP até 2 MB.</Typography>

        <Dialog open={Boolean(removerAlvo)} onClose={() => { if (!ocupado) setRemoverAlvo(null); }} aria-labelledby="produto-galeria-remover-titulo">
            <DialogTitle id="produto-galeria-remover-titulo">Remover imagem?</DialogTitle>
            <DialogContent>
                <Typography variant="body2">{removerAlvo?.principal
                    ? "Esta imagem é a principal. A primeira complementar será promovida automaticamente."
                    : "Esta imagem será removida da galeria do produto."}</Typography>
            </DialogContent>
            <DialogActions>
                <Button type="button" onClick={() => setRemoverAlvo(null)} disabled={ocupado}>Cancelar</Button>
                <Button type="button" color="error" variant="contained" onClick={() => void confirmarRemocao()} disabled={ocupado}>Remover</Button>
            </DialogActions>
        </Dialog>

        <Dialog open={Boolean(visualizar)} onClose={() => setVisualizar(null)} maxWidth="md" fullWidth aria-label="Visualizar imagem do produto">
            <DialogContent sx={{ p: 1, display: "grid", placeItems: "center", minHeight: { xs: 280, sm: 420 } }}>
                {visualizar && <Box component="img" src={visualizar.url} alt={visualizar.principal ? "Imagem principal do produto" : "Imagem complementar do produto"}
                    sx={{ maxWidth: "100%", maxHeight: "75vh", objectFit: "contain" }} />}
            </DialogContent>
            <DialogActions><Button type="button" onClick={() => setVisualizar(null)}>Fechar</Button></DialogActions>
        </Dialog>
        <Snackbar open={Boolean(feedback)} autoHideDuration={5000} onClose={() => setFeedback("")}
            anchorOrigin={{ vertical: "bottom", horizontal: "center" }}>
            <Alert severity="success" variant="filled" onClose={() => setFeedback("")}>{feedback}</Alert>
        </Snackbar>
    </Stack>;
}

function StatusSubstituicao({ item, ocupado, onRetry, onDismiss }: {
    item: Substituicao;
    ocupado: boolean;
    onRetry: () => void;
    onDismiss: () => void;
}) {
    return <Box sx={{ px: 0.5, pb: 0.5 }}>
        {item.erro ? <Stack spacing={0.25}>
            <Typography variant="caption" color="error">{item.erro}</Typography>
            <Stack direction="row" spacing={0.5}>
                <Button type="button" size="small" startIcon={<RefreshRoundedIcon />} disabled={ocupado} onClick={onRetry}>Tentar novamente</Button>
                <Button type="button" size="small" color="inherit" disabled={ocupado} onClick={onDismiss}>Cancelar</Button>
            </Stack>
        </Stack> : <LinearProgress variant={item.percentual ? "determinate" : "indeterminate"} value={item.percentual}
            aria-label={`Substituindo por ${item.arquivo.name}`} />}
    </Box>;
}
