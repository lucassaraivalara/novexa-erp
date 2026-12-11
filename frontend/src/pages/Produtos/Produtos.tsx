import ClassificacaoProdutoCampos from "./ClassificacaoProdutoCampos";
import { semClassificacao, filtrosClassificacao } from "./classificacaoProdutoUtils";
import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import DeleteOutlineRoundedIcon from "@mui/icons-material/DeleteOutlineRounded";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import ContentCopyOutlinedIcon from "@mui/icons-material/ContentCopyOutlined";
import PrintOutlinedIcon from "@mui/icons-material/PrintOutlined";
import {
    Alert, Button, Chip, CircularProgress, Dialog, DialogActions,
    DialogContent, DialogTitle, FormControl, InputLabel, MenuItem, Select, Snackbar,
    Stack, Typography,
} from "@mui/material";
import PageContainer from "../../components/layout/PageContainer";
import PageHeader from "../../components/ui/PageHeader";
import AppTable, { type Coluna, type AcaoTabela } from "../../components/ui/AppTable";
import PageFilters from "../../components/ui/PageFilters";
import {
    atualizarProduto, buscarProdutoPorId, cadastrarProduto, excluirProduto,
    enviarImagemProduto, removerImagemProduto,
    listarProdutosPaginado, obterMensagemDaApi, obterMensagemFalhaUploadImagem,
} from "../../services/produtoService";
import type { Produto, ProdutoInput } from "../../types/produto";
import type { ContextoRetornoProdutosLoja } from "../../types/lojaVirtual";
import { obterEmpresaAtiva } from "../../utils/auth/sessao";
import ProdutoForm from "./ProdutoForm";
import RelatorioPrecosDialog from "./RelatorioPrecosDialog";

const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const quantidade = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 3 });
const normalizarTextoProduto = (texto: string) => texto.normalize("NFKC").toLocaleLowerCase("pt-BR").replace(/[\p{P}\s]/gu, "");
type CampoBuscaProduto = "codigoInterno" | "nome" | "codigoBarras";
const camposBusca = {
    codigoInterno: { rotulo: "Código interno", placeholder: "Pesquisar por código interno…" },
    nome: { rotulo: "Produto", placeholder: "Pesquisar por produto…" },
    codigoBarras: { rotulo: "Código de barras", placeholder: "Pesquisar por código de barras…" },
};

type Notificacao = { mensagem: string; tipo: "success" | "error" };

function Produtos() {
    const empresaId = obterEmpresaAtiva()?.id;
    const location = useLocation();
    const navigate = useNavigate();
    const [produtos, setProdutos] = useState<Produto[]>([]);
    const [erroCarregamento, setErroCarregamento] = useState("");
    const [formularioAberto, setFormularioAberto] = useState(false);
    const [relatorioAberto, setRelatorioAberto] = useState(false);
    const [produtoEmEdicao, setProdutoEmEdicao] = useState<Produto | null>(null);
    const [duplicando, setDuplicando] = useState(false);
    const [carregandoProduto, setCarregandoProduto] = useState(false);
    const [salvando, setSalvando] = useState(false);
    const [erroFormulario, setErroFormulario] = useState("");
    const [produtoParaExcluir, setProdutoParaExcluir] = useState<Produto | null>(null);
    const [excluindo, setExcluindo] = useState(false);
    const [notificacao, setNotificacao] = useState<Notificacao | null>(null);
    const [classificacao, setClassificacao] = useState(semClassificacao);
    const [situacao, setSituacao] = useState("ativas");
    const [campoBusca, setCampoBusca] = useState<CampoBuscaProduto | null>(null);
    const [termoLocal, setTermoLocal] = useState("");
    const [pagina, setPagina] = useState(0);
    const [porPagina, setPorPagina] = useState(25);
    const lojaDeRetornoId = useRef<number | null>(null);
    const contextoLojaDeRetorno = useRef<ContextoRetornoProdutosLoja | null>(null);
    const produtoCriadoComImagemPendenteId = useRef<number | null>(null);

    const [totalItems, setTotalItems] = useState(0);
    const [carregando, setCarregando] = useState(false);
    const [revisao, setRevisao] = useState(0);
    const [ordenacao, setOrdenacao] = useState({ campo: "nome", direcao: "asc" as "asc" | "desc" });
    const termoBusca = termoLocal;
    const recarregar = () => setRevisao(v => v + 1);
    const salvamentoEmAndamento = useRef(false);
    useEffect(() => {
        const controller = new AbortController();
        if (!empresaId) return;
        const timer = setTimeout(() => {
            setCarregando(true);
            listarProdutosPaginado({ ...filtrosClassificacao(classificacao), busca: termoLocal, campoBusca: campoBusca ?? undefined,
                situacao: situacao === "ativas" ? "ativos" : situacao === "inativas" ? "inativos" : "todos",
                page: pagina, size: porPagina, sort: `${ordenacao.campo},${ordenacao.direcao}` }, controller.signal)
                .then(resposta => {
                    if (controller.signal.aborted) return;
                    setProdutos(resposta.items); setTotalItems(resposta.totalItems); setErroCarregamento("");
                    if (pagina > 0 && !resposta.items.length) setPagina(Math.max(0, resposta.totalPages - 1));
                })
                .catch(e => { if (!controller.signal.aborted) setErroCarregamento(obterMensagemDaApi(e, "Não foi possível carregar os produtos. Verifique a conexão ou tente novamente.")); })
                .finally(() => { if (!controller.signal.aborted) setCarregando(false); });
        }, termoLocal.trim() ? 350 : 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [empresaId, termoLocal, campoBusca, situacao, pagina, porPagina, ordenacao, revisao, classificacao]);

    function selecionarCampoBusca(campo: string) {
        if (!(campo in camposBusca)) return;
        setCampoBusca(campo as CampoBuscaProduto); setPagina(0);
    }
    function removerCampoBusca() { setCampoBusca(null); setPagina(0); }

    function abrirCadastro() {
        produtoCriadoComImagemPendenteId.current = null;
        setDuplicando(false);
        setProdutoEmEdicao(null);
        setErroFormulario("");
        setFormularioAberto(true);
    }

    const abrirEdicao = useCallback(async (produto: Pick<Produto, "id">) => {
        if (!empresaId) return;
        produtoCriadoComImagemPendenteId.current = null;
        setDuplicando(false);
        setProdutoEmEdicao({ id: produto.id } as Produto);
        setErroFormulario("");
        setFormularioAberto(true);
        setCarregandoProduto(true);
        try {
            setProdutoEmEdicao(await buscarProdutoPorId(produto.id));
        } catch (erro) {
            setErroFormulario(obterMensagemDaApi(erro, "Não foi possível carregar os dados do produto. Verifique a conexão ou tente novamente."));
        } finally {
            setCarregandoProduto(false);
        }
    }, [empresaId]);

    useEffect(() => {
        const state = location.state as { abrirProdutoId?: unknown; retornarParaLojaId?: unknown; contextoRetornoProdutos?: ContextoRetornoProdutosLoja | null } | null;
        const produtoId = state?.abrirProdutoId;
        const lojaId = state?.retornarParaLojaId;
        if (typeof produtoId !== "number" || !Number.isSafeInteger(produtoId) || produtoId <= 0 || !empresaId) return;
        lojaDeRetornoId.current = typeof lojaId === "number" && Number.isSafeInteger(lojaId) && lojaId > 0 ? lojaId : null;
        contextoLojaDeRetorno.current = state?.contextoRetornoProdutos ?? null;
        navigate(location.pathname, { replace: true, state: null });
        window.setTimeout(() => { void abrirEdicao({ id: produtoId }); }, 0);
    }, [empresaId, location.key, location.pathname, location.state, navigate, abrirEdicao]);

    function retornarParaLojaVirtual() {
        const lojaId = lojaDeRetornoId.current;
        if (lojaId === null) return;
        const contextoRetornoProdutos = contextoLojaDeRetorno.current;
        lojaDeRetornoId.current = null;
        contextoLojaDeRetorno.current = null;
        navigate("/minha-loja-virtual", { state: { reabrirProdutosLojaId: lojaId, contextoRetornoProdutos } });
    }

    async function abrirDuplicacao(produto: Produto) {
        if (!empresaId) return;
        produtoCriadoComImagemPendenteId.current = null;
        setDuplicando(true);
        setProdutoEmEdicao(produto);
        setErroFormulario("");
        setFormularioAberto(true);
        setCarregandoProduto(true);
        try {
            setProdutoEmEdicao(await buscarProdutoPorId(produto.id));
        } catch (erro) {
            setFormularioAberto(false);
            setNotificacao({ mensagem: obterMensagemDaApi(erro, "Não foi possível carregar o produto original."), tipo: "error" });
        } finally {
            setCarregandoProduto(false);
        }
    }

    function fecharFormulario() {
        if (salvando) return;
        const cadastroParcial = produtoCriadoComImagemPendenteId.current !== null;
        produtoCriadoComImagemPendenteId.current = null;
        setFormularioAberto(false);
        setProdutoEmEdicao(null);
        setErroFormulario("");
        if (cadastroParcial) recarregar();
        retornarParaLojaVirtual();
    }

    async function salvarProduto(dados: ProdutoInput, arquivoImagem: File | null, removerImagem: boolean) {
        if (salvamentoEmAndamento.current) return;
        salvamentoEmAndamento.current = true;
        setSalvando(true);
        setErroFormulario("");
        const produtoOriginal = produtoEmEdicao && !duplicando ? produtoEmEdicao : null;
        const criandoProduto = produtoOriginal === null;
        const idCadastroPendente = criandoProduto ? produtoCriadoComImagemPendenteId.current : null;
        let etapa = produtoOriginal || idCadastroPendente !== null ? "atualização do produto" : "cadastro do produto";
        let produtoPersistido: Produto | null = null;
        try {
            const produtoSalvo = produtoOriginal
                ? await atualizarProduto(produtoOriginal.id, dados)
                : idCadastroPendente !== null
                    ? await atualizarProduto(idCadastroPendente, dados)
                    : await cadastrarProduto(dados);
            produtoPersistido = produtoSalvo;
            if (criandoProduto && idCadastroPendente === null && arquivoImagem) {
                produtoCriadoComImagemPendenteId.current = produtoSalvo.id;
            }
            if (arquivoImagem) {
                etapa = "envio da imagem";
                await enviarImagemProduto(produtoSalvo.id, arquivoImagem);
            } else if (produtoOriginal && removerImagem) {
                etapa = "remoção da imagem";
                await removerImagemProduto(produtoSalvo.id);
            }
            produtoCriadoComImagemPendenteId.current = null;
            if (produtoEmEdicao && !duplicando) {
                setNotificacao({ mensagem: "Produto atualizado com sucesso.", tipo: "success" });
            } else {
                setNotificacao({ mensagem: "Produto cadastrado com sucesso.", tipo: "success" });
            }
            setFormularioAberto(false);
            setProdutoEmEdicao(null);
            recarregar();
            retornarParaLojaVirtual();
        } catch (erro) {
            const mensagem = etapa === "envio da imagem"
                ? obterMensagemFalhaUploadImagem(erro, "não foi possível concluir a operação.")
                : obterMensagemDaApi(erro, "não foi possível concluir a operação.");
            const complementoParcial = produtoPersistido && etapa === "envio da imagem"
                ? criandoProduto
                    ? " O produto foi salvo, mas a imagem ficou pendente. Tente salvar novamente para reenviá-la sem duplicar o cadastro."
                    : " Os dados do produto foram salvos, mas a imagem ficou pendente. Tente salvar novamente para reenviá-la."
                : "";
            setErroFormulario(`${etapa}: ${mensagem}${complementoParcial}`);
        } finally {
            salvamentoEmAndamento.current = false;
            setSalvando(false);
        }
    }

    async function confirmarExclusao() {
        if (!empresaId || !produtoParaExcluir || excluindo) return;
        setExcluindo(true);
        try {
            await excluirProduto(produtoParaExcluir.id);
            setProdutoParaExcluir(null);
            setNotificacao({ mensagem: "Produto inativado com sucesso.", tipo: "success" });
            recarregar();
        } catch (erro) {
            setNotificacao({ mensagem: obterMensagemDaApi(erro, "Não foi possível inativar o produto."), tipo: "error" });
        } finally {
            setExcluindo(false);
        }
    }

    if (!empresaId) {
        return (
            <PageContainer>
                <PageHeader titulo="Produtos" descricao="Gerencie os produtos do seu negócio." />
                <Alert severity="warning">Não foi encontrada uma empresa ativa nesta sessão. Entre novamente no sistema.</Alert>
            </PageContainer>
        );
    }

    const renderCodigo = (_: unknown, linha: Produto): React.ReactNode => (
        <Stack sx={{ gap: 0.125, minWidth: 0 }}>
            <Typography sx={{ fontSize: "0.85rem", fontWeight: 650, overflow: "hidden", textOverflow: "ellipsis" }}>
                {linha.codigoInterno?.trim() || "Sem código interno"}
            </Typography>
            {linha.codigoBarras && <Typography color="text.secondary" sx={{ fontSize: "0.72rem", overflow: "hidden", textOverflow: "ellipsis" }}>
                Barras: {linha.codigoBarras}
            </Typography>}
        </Stack>
    );

    const renderNome = (_: unknown, linha: Produto): React.ReactNode => {
        const descricao = linha.descricao?.trim();
        const descricaoNormalizada = normalizarTextoProduto(descricao ?? "");
        const fornecedor = linha.fornecedor?.razaoSocial?.trim();
        const metadados = [
            linha.marca?.nome?.trim(),
            linha.categoria?.nome?.trim(),
            linha.subcategoria?.nome?.trim(),
            fornecedor ? `${fornecedor}${linha.fornecedor?.ativo === false ? " (inativo)" : ""}` : null,
        ].filter(Boolean).join(" · ");

        return (
            <Stack sx={{ gap: 0.125, minWidth: 0 }}>
                <Typography sx={{ fontSize: "0.875rem", fontWeight: 650, lineHeight: 1.4, whiteSpace: "normal", overflowWrap: "anywhere" }}>
                    {linha.nome}{linha.composto ? " (Kit/Combo)" : ""}
                </Typography>
                {descricaoNormalizada && descricaoNormalizada !== normalizarTextoProduto(linha.nome) && (
                    <Typography color="text.secondary" noWrap title={descricao} sx={{ fontSize: "0.75rem", lineHeight: 1.4 }}>{descricao}</Typography>
                )}
                {metadados && (
                    <Typography color="text.secondary" noWrap title={metadados} sx={{ fontSize: "0.75rem", lineHeight: 1.4 }}>{metadados}</Typography>
                )}
            </Stack>
        );
    };

    const renderPreco = (valor: unknown): React.ReactNode => <span style={{ fontVariantNumeric: "tabular-nums" }}>{moeda.format(Number(valor))}</span>;
    const renderEstoque = (valor: unknown, linha: Produto): React.ReactNode => <span style={{ fontVariantNumeric: "tabular-nums" }}>{linha.controlaEstoque ? quantidade.format(Number(valor)) : "Não controla"}</span>;
    const renderSituacao = (valor: unknown): React.ReactNode => <Chip size="small" label={valor ? "Ativo" : "Inativo"} color={valor ? "success" : "default"} variant={valor ? "filled" : "outlined"} />;

    const colunas: Coluna<Produto>[] = [
        { campo: "codigoInterno", cabecalho: "Código interno", largura: 180, pesquisavel: true, ordenavel: true, render: renderCodigo },
        { campo: "nome", cabecalho: "Produto", largura: 300, pesquisavel: true, ordenavel: true, render: renderNome },
        { campo: "unidadeMedida", cabecalho: "Unidade", largura: 110 },
        { campo: "precoVenda", cabecalho: "Preço de venda", largura: 160, ordenavel: true, alinhar: "right", render: renderPreco },
        { campo: "estoqueAtual", cabecalho: "Estoque", largura: 120, ordenavel: true, alinhar: "right", render: renderEstoque },
        { campo: "ativo", cabecalho: "Situação", largura: 140, ordenavel: true, render: renderSituacao },
    ];

    const acoes: AcaoTabela<Produto>[] = [
        {
            rotulo: "Editar",
            icone: <EditOutlinedIcon fontSize="small" />,
            onClick: abrirEdicao,
            tooltip: "Editar produto",
        },
        {
            rotulo: "Duplicar",
            icone: <ContentCopyOutlinedIcon fontSize="small" />,
            onClick: abrirDuplicacao,
            tooltip: "Criar novo produto baseado neste",
        },
        {
            rotulo: "Inativar",
            icone: <DeleteOutlineRoundedIcon fontSize="small" />,
            onClick: (p) => setProdutoParaExcluir(p),
            desabilitado: (p) => !p.ativo,
            cor: "error",
            tooltip: "Inativar produto",
        },
    ];

    return (
        <PageContainer>
            <PageHeader
                titulo="Produtos"
                descricao="Cadastre e mantenha os dados dos produtos. Registre o recebimento de mercadorias em Estoque."
                acaoPrincipal={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={abrirCadastro}>Novo produto</Button>}
                acoesSecundarias={<Stack direction="row" sx={{ flexWrap: "wrap", gap: 1 }}>
                    <Button variant="outlined" startIcon={<PrintOutlinedIcon />} onClick={() => setRelatorioAberto(true)}>Relatório de preços</Button>
                </Stack>}
            />

            {erroCarregamento && (
                <Alert severity="error" action={<Button color="inherit" size="small" onClick={() => recarregar()}>Tentar novamente</Button>}>
                    {erroCarregamento}
                </Alert>
            )}

            <Stack spacing={1.5}>
                <PageFilters
                    campoBuscaAtivo={campoBusca === null ? undefined : { rotulo: camposBusca[campoBusca].rotulo, onRemover: removerCampoBusca }}
                    busca={{
                        placeholder: campoBusca === null ? "Pesquisar por nome, código interno ou código de barras…" : camposBusca[campoBusca].placeholder,
                        onChange: (valor) => { setErroCarregamento(""); setTermoLocal(valor); setPagina(0); },
                        onKeyDown: (evento) => { if (evento.key === "Enter") { evento.preventDefault(); recarregar(); } },
                        valor: termoBusca,
                        carregando: carregando,
                    }}
                >
                    <FormControl size="small" sx={{ minWidth: { xs: "100%", sm: 160 }, flex: "0 0 auto" }}>
                        <InputLabel id="produto-situacao-label">Situação</InputLabel>
                        <Select
                            labelId="produto-situacao-label"
                            label="Situação"
                            value={situacao}
                            inputProps={{ "aria-label": "Filtrar produtos por situação", name: "situacao" }}
                            onChange={(e) => { setSituacao(e.target.value); setPagina(0); }}
                        >
                            <MenuItem value="todas">Todas</MenuItem>
                            <MenuItem value="ativas">Ativas</MenuItem>
                            <MenuItem value="inativas">Inativas</MenuItem>
                        </Select>
                    </FormControl>
                </PageFilters>
                <ClassificacaoProdutoCampos valor={classificacao} onChange={valor => { setClassificacao(valor); setPagina(0); }} />

                <AppTable
                    colunas={colunas}
                    buscaPorColuna={{ campo: campoBusca, onSelecionar: selecionarCampoBusca }}
                    linhas={produtos}
                    carregando={carregando && !produtos.length}
                    obterChaveLinha={(p) => p.id}
                    vazio={{
                        titulo: termoBusca.trim() || situacao !== "todas" ? "Nenhum produto encontrado" : "Nenhum produto cadastrado",
                        descricao: termoBusca.trim() || situacao !== "todas" ? "Tente ajustar a busca ou o filtro de situação." : "Use “Novo produto” para iniciar seu catálogo.",
                        acao: !termoBusca.trim() && situacao === "todas" ? <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={abrirCadastro}>Novo produto</Button> : undefined,
                    }}
                    acoes={acoes}
                    compacta
                    sx={{ "& .MuiTableCell-root": { py: 0.75 } }}
                    alturaCorpo={480}
                    minWidth={1214}
                    ordenacaoRemota
                    ordenacao={{ ...ordenacao, onSort: campo => {
                        setPagina(0);
                        setOrdenacao(atual => ({ campo, direcao: atual.campo === campo && atual.direcao === "asc" ? "desc" : "asc" }));
                    } }}
                    paginacao={{
                        pagina,
                        linhasPorPagina: porPagina,
                        total: totalItems,
                        onPageChange: setPagina,
                        onRowsPerPageChange: (valor) => { setPorPagina(valor); setPagina(0); },
                        opcoesLinhasPorPagina: [10, 25, 50],
                    }}
                />
            </Stack>

            {relatorioAberto && <RelatorioPrecosDialog key={empresaId} onFechar={() => setRelatorioAberto(false)} />}

            <ProdutoForm
                aberto={formularioAberto}
                produto={produtoEmEdicao}
                duplicando={duplicando}
                carregandoProduto={carregandoProduto}
                key={produtoEmEdicao ? `${duplicando ? "duplicar" : "editar"}-${produtoEmEdicao.id}-${carregandoProduto ? "carregando" : "pronto"}` : `novo-${formularioAberto}`}
                salvando={salvando}
                erroExterno={erroFormulario}
                onFechar={fecharFormulario}
                onSalvar={salvarProduto}
            />

            <Dialog open={produtoParaExcluir !== null} onClose={excluindo ? undefined : () => setProdutoParaExcluir(null)} maxWidth="xs" fullWidth>
                <DialogTitle>Inativar produto?</DialogTitle>
                <DialogContent><Typography>O produto <strong>{produtoParaExcluir?.nome}</strong> será marcado como inativo e continuará no histórico.</Typography></DialogContent>
                <DialogActions sx={{ px: 3, pb: 2 }}>
                    <Button onClick={() => setProdutoParaExcluir(null)} disabled={excluindo}>Cancelar</Button>
                    <Button color="error" variant="contained" onClick={() => void confirmarExclusao()} disabled={excluindo}>
                        {excluindo ? <CircularProgress size={22} color="inherit" /> : "Inativar"}
                    </Button>
                </DialogActions>
            </Dialog>

            <Snackbar open={notificacao !== null} autoHideDuration={4500} onClose={() => setNotificacao(null)} anchorOrigin={{ vertical: "bottom", horizontal: "right" }}>
                <Alert severity={notificacao?.tipo ?? "success"} variant="filled" onClose={() => setNotificacao(null)}>{notificacao?.mensagem}</Alert>
            </Snackbar>
        </PageContainer>
    );
}

export default Produtos;
