import { useEffect, useRef, useState, type FormEvent } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import EditRoundedIcon from "@mui/icons-material/EditRounded";
import PowerSettingsNewRoundedIcon from "@mui/icons-material/PowerSettingsNewRounded";
import Inventory2RoundedIcon from "@mui/icons-material/Inventory2Rounded";
import ContentCopyRoundedIcon from "@mui/icons-material/ContentCopyRounded";
import StorefrontOutlinedIcon from "@mui/icons-material/StorefrontOutlined";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { LojaCabecalho, LojaIndicadores } from "./LojaVirtualVisual";
import { lojaTabelaSx } from "./lojaTabelaSx";
import ProdutosLojaVirtual from "./ProdutosLojaVirtual";
import CampoTexto from "../../components/ui/CampoTexto";
import CadastroDialog from "../../components/ui/CadastroDialog";
import PageContainer from "../../components/layout/PageContainer";
import AppTable, { type AcaoTabela, type Coluna } from "../../components/ui/AppTable";
import { Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, InputAdornment, MenuItem, Paper, Stack, Typography } from "@mui/material";
import {
    alterarSituacaoLojaVirtual,
    atualizarLojaVirtual,
    consultarLojaVirtual,
    criarLojaVirtual,
    listarLojasVirtuais,
    mensagemLojaVirtual,
} from "../../services/lojaVirtualService";
import type { ContextoRetornoProdutosLoja, LojaVirtual } from "../../types/lojaVirtual";
import type { PaginaResponse } from "../../types/paginacao";

function contextoRetornoValido(valor: unknown): valor is ContextoRetornoProdutosLoja {
    if (typeof valor !== "object" || valor === null) return false;
    const contexto = valor as Partial<ContextoRetornoProdutosLoja>;
    return Number.isSafeInteger(contexto.pagina) && contexto.pagina! >= 0
        && [10, 25, 50].includes(contexto.tamanho ?? 0)
        && typeof contexto.busca === "string"
        && ["TODOS", "PUBLICADOS", "NAO_PUBLICADOS", "DISPONIVEIS", "PENDENTES", "SEM_IMAGEM"].includes(contexto.situacao ?? "")
        && Number.isSafeInteger(contexto.produtoId) && contexto.produtoId! > 0;
}

function LojaVirtualForm({
    loja,
    onFechar,
    onSalvo,
}: {
    loja: LojaVirtual | null;
    onFechar: () => void;
    onSalvo: (loja: LojaVirtual, criada: boolean) => void;
}) {
    const [nome, setNome] = useState(loja?.nome ?? "");
    const [erro, setErro] = useState("");
    const [salvando, setSalvando] = useState(false);
    const envioEmAndamento = useRef(false);

    async function salvar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        if (envioEmAndamento.current) return;

        const nomeNormalizado = nome.trim();
        if (!nomeNormalizado || nomeNormalizado.length > 120) {
            setErro("Informe um nome com até 120 caracteres.");
            return;
        }

        setErro("");
        envioEmAndamento.current = true;
        setSalvando(true);
        try {
            const resultado = loja
                ? await atualizarLojaVirtual(loja.id, { nome: nomeNormalizado })
                : await criarLojaVirtual({ nome: nomeNormalizado });
            onSalvo(resultado, !loja);
        } catch (erroSalvar) {
            setErro(mensagemLojaVirtual(erroSalvar, "Não foi possível salvar a loja."));
        } finally {
            envioEmAndamento.current = false;
            setSalvando(false);
        }
    }

    return (
        <CadastroDialog
            aberto
            variante="compact"
            titulo={loja ? "Editar loja virtual" : "Adicionar loja virtual"}
            descricao="Cadastre a loja para selecionar os produtos que serão apresentados no Site-Loja."
            salvando={salvando}
            onFechar={onFechar}
            onSubmit={salvar}
            textoSalvar={loja ? "Salvar alterações" : "Adicionar loja virtual"}
        >
            <Stack spacing={2}>
                {salvando && <span role="status">Salvando loja…</span>}
                {erro && <Alert severity="error">{erro}</Alert>}
                <CampoTexto
                    label="Nome da loja"
                    placeholder="Ex.: Loja principal"
                    value={nome}
                    onChange={(evento) => setNome(evento.target.value)}
                    autoFocus
                    fullWidth
                    required
                    disabled={salvando}
                    slotProps={{ htmlInput: { maxLength: 120 } }}
                />
                {loja ? (
                    <Stack component="details" spacing={1}>
                    <Typography component="summary" sx={{ cursor: "pointer" }}>Configuração técnica</Typography><CampoTexto
                        label="Identificador público (UUID)"
                        value={loja.publicId}
                        fullWidth
                        disabled={salvando}
                        helperText="Identificador estável gerado pelo ERP; não pode ser alterado."
                        slotProps={{ htmlInput: { readOnly: true } }}
                    /><Button startIcon={<ContentCopyRoundedIcon />} onClick={() => void navigator.clipboard?.writeText(loja.publicId)}>Copiar identificador</Button>
                    </Stack>
                ) : (
                    <Alert severity="info">
                        O identificador público será gerado pelo ERP ao salvar.
                    </Alert>
                )}
            </Stack>
        </CadastroDialog>
    );
}

export default function MinhaLojaVirtual() {
    const location = useLocation();
    const navigate = useNavigate();
    const [pagina, setPagina] = useState(0);
    const [linhasPorPagina, setLinhasPorPagina] = useState(25);
    const [dados, setDados] = useState<PaginaResponse<LojaVirtual> | null>(null);
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [erroSituacao, setErroSituacao] = useState("");
    const [aviso, setAviso] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [form, setForm] = useState<LojaVirtual | null | undefined>(undefined);
    const [lojaSituacao, setLojaSituacao] = useState<LojaVirtual | null>(null);
    const [alterandoSituacao, setAlterandoSituacao] = useState(false);
    const situacaoEmAndamento = useRef(false);
    const [lojaProdutos, setLojaProdutos] = useState<LojaVirtual | null>(null);
    const [contextoRetornoProdutos, setContextoRetornoProdutos] = useState<ContextoRetornoProdutosLoja | null>(null);
    const [busca, setBusca] = useState("");
    const [situacao, setSituacao] = useState("TODAS");
    const [integracao, setIntegracao] = useState("TODAS");

    useEffect(() => {
        const state = location.state as { reabrirProdutosLojaId?: unknown; contextoRetornoProdutos?: unknown } | null;
        const lojaId = state?.reabrirProdutosLojaId;
        if (typeof lojaId !== "number" || !Number.isSafeInteger(lojaId) || lojaId <= 0) return;
        let ativa = true;
        void consultarLojaVirtual(lojaId)
            .then((loja) => {
                if (!ativa) return;
                setContextoRetornoProdutos(contextoRetornoValido(state?.contextoRetornoProdutos) ? state.contextoRetornoProdutos : null);
                setLojaProdutos(loja);
                navigate(location.pathname, { replace: true, state: null });
            })
            .catch((erroConsulta) => {
                if (!ativa) return;
                setContextoRetornoProdutos(null);
                setErro(mensagemLojaVirtual(erroConsulta, "Não foi possível retornar aos produtos da loja."));
                navigate(location.pathname, { replace: true, state: null });
            });
        return () => { ativa = false; };
    }, [location.key, location.pathname, location.state, navigate]);

    useEffect(() => {
        const controle = new AbortController();

        async function carregar() {
            setCarregando(true);
            setErro("");

            try {
                const resultado = await listarLojasVirtuais(
                    { page: pagina, size: linhasPorPagina, sort: "nome,asc", ativo: situacao === "TODAS" ? undefined : situacao === "ATIVAS" },
                    controle.signal
                );
                if (controle.signal.aborted) return;

                setDados(resultado);
                setPagina(resultado.page);
                setLinhasPorPagina(resultado.size);

                if (resultado.page > 0 && resultado.items.length === 0) {
                    setPagina(Math.max(0, resultado.totalPages - 1));
                }
            } catch (erroConsulta) {
                if (controle.signal.aborted) return;
                setDados(null);
                setErro(mensagemLojaVirtual(erroConsulta, "Não foi possível carregar as lojas."));
            } finally {
                if (!controle.signal.aborted) setCarregando(false);
            }
        }

        void carregar();
        return () => controle.abort();
    }, [pagina, linhasPorPagina, tentativa, situacao]);

    async function confirmarSituacao() {
        if (!lojaSituacao || situacaoEmAndamento.current) return;
        situacaoEmAndamento.current = true;
        setAlterandoSituacao(true);
        setErroSituacao("");
        try {
            const atualizada = await alterarSituacaoLojaVirtual(lojaSituacao.id, !lojaSituacao.ativo);
            setDados((anterior) => anterior && ({
                ...anterior,
                items: anterior.items.map((item) => item.id === atualizada.id ? atualizada : item),
            }));
            setAviso(atualizada.ativo ? "Loja ativada." : "Loja desativada.");
            setLojaSituacao(null);
        } catch (erroAtualizacao) {
            setErroSituacao(mensagemLojaVirtual(erroAtualizacao, "Não foi possível alterar a situação da loja."));
        } finally {
            situacaoEmAndamento.current = false;
            setAlterandoSituacao(false);
        }
    }

    function concluirCadastro(loja: LojaVirtual, criada: boolean) {
        setForm(undefined);
        setAviso(criada ? "Loja cadastrada." : "Alterações salvas.");
        if (criada) setPagina(0);
        setTentativa((valor) => valor + 1);
        if (!criada) {
            setDados((anterior) => anterior && ({
                ...anterior,
                items: anterior.items.map((item) => item.id === loja.id ? loja : item),
            }));
        }
    }

    const colunas: Coluna<LojaVirtual>[] = [
        { campo: "nome", cabecalho: "Loja", largura: 250, render: (_, loja) => <Stack direction="row" spacing={1.5} sx={{ alignItems: "center" }}><Box sx={{ display: "grid", placeItems: "center", width: 48, height: 48, flexShrink: 0, borderRadius: 2, bgcolor: loja.ativo ? "primary.light" : "action.hover", color: loja.ativo ? "primary.main" : "text.secondary" }}><StorefrontOutlinedIcon /></Box><Typography sx={{ fontWeight: 700, whiteSpace: "normal", overflowWrap: "anywhere" }}>{loja.nome}</Typography></Stack> },
        { campo: "gerenciar", cabecalho: "Produtos", largura: 230, render: (_, loja) => <Button variant="contained" size="small" startIcon={<Inventory2RoundedIcon />} disabled={carregando || form !== undefined || lojaSituacao !== null} onClick={() => { setContextoRetornoProdutos(null); setLojaProdutos(loja); }}>Gerenciar produtos</Button> },
        {
            campo: "tipoIntegracao",
            cabecalho: "Integração",
            render: (valor) => valor === "SITE_LOJA" ? "Site-Loja" : String(valor ?? "—"),
        },
        {
            campo: "ativo",
            cabecalho: "Situação",
            render: (_, loja) => (
                <Chip
                    size="small"
                    label={loja.ativo ? "Ativa" : "Inativa"}
                    color={loja.ativo ? "success" : "default"}
                    variant="filled"
                />
            ),
        },
    ];

    const acoes: AcaoTabela<LojaVirtual>[] = [
        {
            rotulo: "Editar",
            icone: <EditRoundedIcon />,
            onClick: (loja) => setForm(loja),
            desabilitado: (loja) => carregando || lojaSituacao?.id === loja.id,
        },
        {
            rotulo: "Ativar / desativar",
            icone: <PowerSettingsNewRoundedIcon />,
            tooltip: "Ativar ou desativar loja",
            onClick: (loja) => {
                setErroSituacao("");
                setLojaSituacao(loja);
            },
            desabilitado: (loja) => carregando || alterandoSituacao || form?.id === loja.id,
        },
    ];

    if (lojaProdutos) return <PageContainer><ProdutosLojaVirtual key={lojaProdutos.id} loja={lojaProdutos} contextoRetorno={contextoRetornoProdutos} onVoltar={() => { setLojaProdutos(null); setContextoRetornoProdutos(null); }} /></PageContainer>;

    const completa = Boolean(dados && dados.items.length === dados.totalItems && situacao === "TODAS");
    const lojasVisiveis = (dados?.items ?? []).filter(loja => loja.nome.toLocaleLowerCase("pt-BR").includes(busca.trim().toLocaleLowerCase("pt-BR")) && (integracao === "TODAS" || loja.tipoIntegracao === integracao));

    return (
        <PageContainer>
            <LojaCabecalho
                titulo="Minha Loja Virtual"
                descricao="Cadastre e gerencie as lojas virtuais da empresa."
                acao={(
                    <Button
                        variant="contained"
                        startIcon={<AddRoundedIcon />}
                        onClick={() => setForm(null)}
                    >
                        Adicionar loja virtual
                    </Button>
                )}
            />
            <LojaIndicadores itens={[
                { titulo: "Lojas ativas", valor: completa ? dados!.items.filter(loja => loja.ativo).length : null, detalhe: completa ? `de ${dados!.totalItems} lojas cadastradas` : "Total global não disponível nesta consulta", tipo: "loja" },
                { titulo: "Produtos publicados", valor: null, detalhe: "Consulte os produtos de cada loja", tipo: "produto" },
                { titulo: "Pendências", valor: null, detalhe: "Consulte Revisar cadastro em cada loja", tipo: "aviso" },
                { titulo: "Integrações", valor: completa ? dados!.items.filter(loja => loja.tipoIntegracao).length : null, detalhe: "Configurações de loja, sem verificação online", tipo: "integracao" },
            ]} />
            <Paper variant="outlined" sx={{ p: 2, borderRadius: 2 }}>
                <Stack direction={{ xs: "column", md: "row" }} spacing={2}>
                    <CampoTexto label="Buscar loja nesta página" value={busca} onChange={evento => setBusca(evento.target.value)} placeholder="Digite o nome da loja…" size="small" fullWidth slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchRoundedIcon fontSize="small" /></InputAdornment> } }} />
                    <CampoTexto select label="Situação" value={situacao} size="small" sx={{ minWidth: { md: 200 } }} onChange={evento => { setSituacao(evento.target.value); setPagina(0); setBusca(""); }}><MenuItem value="TODAS">Todas</MenuItem><MenuItem value="ATIVAS">Ativas</MenuItem><MenuItem value="INATIVAS">Inativas</MenuItem></CampoTexto>
                    <CampoTexto select label="Integração nesta página" value={integracao} size="small" sx={{ minWidth: { md: 220 } }} onChange={evento => setIntegracao(evento.target.value)}><MenuItem value="TODAS">Todas</MenuItem><MenuItem value="SITE_LOJA">Site-Loja</MenuItem></CampoTexto>
                </Stack>
            </Paper>
            {aviso && <Alert severity="success" onClose={() => setAviso("")}>{aviso}</Alert>}
            {erro ? (
                <Alert
                    severity="error"
                    action={<Button color="inherit" onClick={() => setTentativa((valor) => valor + 1)}>Tentar novamente</Button>}
                >
                    {aviso ? `${erro} A operação anterior foi confirmada. Tente atualizar a lista.` : erro}
                </Alert>
            ) : (
                <AppTable
                    colunas={colunas}
                    linhas={lojasVisiveis}
                    sx={lojaTabelaSx}
                    obterChaveLinha={(loja) => loja.id}
                    carregando={carregando}
                    minWidth={850}
                    vazio={{
                        titulo: busca || integracao !== "TODAS" ? "Nenhuma loja nesta página corresponde aos filtros" : "Nenhuma loja cadastrada",
                        descricao: busca || integracao !== "TODAS" ? "Limpe a busca ou altere a integração para visualizar as lojas desta página." : "Adicione uma loja para escolher os produtos do seu catálogo.",
                        acao: (
                            <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setForm(null)}>
                                Adicionar loja virtual
                            </Button>
                        ),
                    }}
                    acoes={acoes}
                    paginacao={{
                        pagina,
                        linhasPorPagina,
                        total: dados?.totalItems ?? 0,
                        onPageChange: setPagina,
                        onRowsPerPageChange: (quantidade) => {
                            setLinhasPorPagina(quantidade);
                            setPagina(0);
                        },
                        opcoesLinhasPorPagina: [10, 25, 50],
                    }}
                />
            )}
            <Alert role="note" severity="info" sx={{ border: 1, borderColor: "divider", bgcolor: "primary.light", color: "text.primary", py: 1.5, borderRadius: 2, "& .MuiAlert-icon": { color: "primary.main" } }}><Typography variant="subtitle2">Organização de produtos e categorias</Typography>Os produtos e as categorias pertencem ao cadastro mestre do ERP. Use Gerenciar produtos para escolher o que exibir em cada loja virtual.</Alert>
            {form !== undefined && (
                <LojaVirtualForm
                    key={form?.id ?? "nova"}
                    loja={form}
                    onFechar={() => setForm(undefined)}
                    onSalvo={concluirCadastro}
                />
            )}
            {lojaSituacao && (
                <Dialog
                    open
                    onClose={alterandoSituacao ? undefined : () => {
                        setLojaSituacao(null);
                        setErroSituacao("");
                    }}
                    aria-labelledby="loja-situacao-titulo"
                >
                    <DialogTitle id="loja-situacao-titulo">
                        {lojaSituacao.ativo ? "Desativar loja virtual?" : "Ativar loja virtual?"}
                    </DialogTitle>
                    <DialogContent>
                        {alterandoSituacao && <span role="status">Atualizando situação da loja…</span>}
                        <DialogContentText>
                            {lojaSituacao.ativo
                                ? `A loja “${lojaSituacao.nome}” deixará de ficar ativa. Suas publicações serão preservadas.`
                                : `A loja “${lojaSituacao.nome}” ficará ativa novamente.`}
                        </DialogContentText>
                        {erroSituacao && <Alert severity="error" sx={{ mt: 2 }}>{erroSituacao}</Alert>}
                    </DialogContent>
                    <DialogActions>
                        <Button disabled={alterandoSituacao} onClick={() => {
                            setLojaSituacao(null);
                            setErroSituacao("");
                        }}>Cancelar</Button>
                        <Button
                            variant="contained"
                            disableElevation
                            aria-busy={alterandoSituacao}
                            disabled={alterandoSituacao}
                            onClick={confirmarSituacao}
                        >
                            {alterandoSituacao ? "Atualizando…" : lojaSituacao.ativo ? "Desativar loja" : "Ativar loja"}
                        </Button>
                    </DialogActions>
                </Dialog>
            )}
        </PageContainer>
    );
}
