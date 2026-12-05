import { useEffect, useId, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import CloseRoundedIcon from "@mui/icons-material/CloseRounded";
import ImageNotSupportedOutlinedIcon from "@mui/icons-material/ImageNotSupportedOutlined";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { Alert, Avatar, Box, Button, Checkbox, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, FormControlLabel, IconButton, InputAdornment, Paper, Popover, Radio, RadioGroup, Stack, TablePagination, TextField, Typography, useMediaQuery, useTheme } from "@mui/material";
import { LojaCabecalho, LojaIndicadores } from "./LojaVirtualVisual";
import { lojaTabelaSx } from "./lojaTabelaSx";
import AppTable, { type Coluna } from "../../components/ui/AppTable";
import CampoTexto from "../../components/ui/CampoTexto";
import LoadingState from "../../components/ui/LoadingState";
import EmptyState from "../../components/ui/EmptyState";
import { alterarPublicacaoLojaVirtual, alterarPublicacoesLojaVirtual, consultarResumoProdutosLojaVirtual, listarProdutosLojaVirtual, mensagemLojaVirtual, revisarClassificacaoOnlineLojaVirtual } from "../../services/lojaVirtualService";
import type { LojaVirtual, PendenciaPublicacaoLoja, ProdutoLojaVirtual, ResultadoPublicacaoLoja, ResumoProdutosLojaVirtual, SituacaoProdutosLoja } from "../../types/lojaVirtual";
import type { PaginaResponse } from "../../types/paginacao";
import { obterSessao } from "../../utils/auth/sessao";

const motivos: Record<string, string> = {
    PRODUTO_INATIVO: "Produto inativo. Reative-o no cadastro antes de publicar.",
    PRECO_INVALIDO: "Preço inválido. Informe um preço de venda maior que zero no cadastro.",
    PRODUTO_COMPOSTO: "Kits e produtos compostos não podem ser publicados nesta etapa.",
    CLASSIFICACAO_PENDENTE: "A classificação precisa ser revisada por um ADMIN antes da publicação.",
    PRODUTO_RESTRITO: "Este produto está sujeito a uma restrição de exposição neste canal e não pode ser publicado.",
    CONFIRMACAO_AVISOS_NECESSARIA: "Confirme os avisos dispensáveis antes de publicar.",
    LOJA_INATIVA: "Loja inativa. Ative a loja antes de publicar.",
    PRODUTO_NAO_ENCONTRADO: "Produto não encontrado. Atualize a lista antes de tentar novamente.",
};

function explicarMotivo(motivo: string) {
    return motivos[motivo] ?? "Operação recusada pelo servidor. Atualize a lista e tente novamente.";
}

type ResultadoExibido = ResultadoPublicacaoLoja & { nome: string };

function pendenciasDoProduto(produto: ProdutoLojaVirtual): PendenciaPublicacaoLoja[] {
    if (produto.pendencias?.length) return produto.pendencias;
    const pendenciasElegibilidade = produto.disponibilidade?.elegibilidade?.pendencias;
    if (pendenciasElegibilidade?.length) return pendenciasElegibilidade;
    const codigo = produto.motivo ?? produto.disponibilidade?.elegibilidade?.motivo ?? null;
    if (!codigo) return [];
    const lojaInativa = codigo === "LOJA_INATIVA";
    const classificacaoPendente = codigo === "CLASSIFICACAO_PENDENTE";
    const produtoRestrito = codigo === "PRODUTO_RESTRITO";
    return [{
        codigo,
        categoria: lojaInativa ? "LOJA" : "RESTRICAO",
        titulo: lojaInativa ? "Loja inativa" : classificacaoPendente ? "Classificação precisa de revisão" : produtoRestrito ? "Produto com restrição de exposição" : "Impedimento informado pelo ERP",
        descricao: lojaInativa ? "A loja está inativa e não aceita novas publicações." : explicarMotivo(codigo),
        camposResponsaveis: produtoRestrito ? ["Regra de exposição: produto restrito"] : classificacaoPendente ? ["classificação regulatória"] : [],
        orientacao: produtoRestrito
            ? "A edição do cadastro não remove esta restrição. Selecione outro produto autorizado para a loja."
            : classificacaoPendente
                ? "Revise a classificação com um ADMIN; o texto do nome, sozinho, não decide a permissão."
                : "",
        acao: lojaInativa ? "ATIVAR_LOJA" : classificacaoPendente ? "REVISAR_CLASSIFICACAO" : "NENHUMA",
        confirmavel: false,
    }];
}

function PendenciasProduto({ produto, pendencias, onAtivarLoja }: {
    produto: ProdutoLojaVirtual;
    pendencias: PendenciaPublicacaoLoja[];
    onAtivarLoja: () => void;
}) {
    const id = useId();
    const [ancora, setAncora] = useState<HTMLButtonElement | null>(null);
    const bloqueios = pendencias.filter(item => !item.confirmavel).length;
    const avisos = pendencias.length - bloqueios;
    const rotuloBloqueios = bloqueios > 0 ? `${bloqueios} bloqueio${bloqueios === 1 ? "" : "s"}` : "";
    const rotuloAvisos = avisos > 0 ? `${avisos} aviso${avisos === 1 ? "" : "s"}` : "";
    const rotulo = [rotuloBloqueios, rotuloAvisos].filter(Boolean).join(" e ");

    return <>
        <Button size="small" color={bloqueios ? "error" : "warning"}
            sx={{ px: 0.5, minWidth: 0, maxWidth: "100%", textAlign: "left", lineHeight: 1.35,
                whiteSpace: "normal", "&.Mui-focusVisible": { outline: "2px solid", outlineOffset: 1 } }}
            aria-haspopup="dialog" aria-expanded={Boolean(ancora)} aria-controls={ancora ? id : undefined}
            aria-label={`Ver ${rotulo} de ${produto.nome}`}
            onClick={evento => setAncora(evento.currentTarget)}>
            <Box component="span">
                {rotuloBloqueios && <Box component="span" sx={{ display: "block", color: "error.main" }}>{rotuloBloqueios}</Box>}
                {rotuloAvisos && <Box component="span" sx={{ display: "block", color: "warning.main" }}>{rotuloAvisos}</Box>}
            </Box>
        </Button>
        <Popover open={Boolean(ancora)} anchorEl={ancora} onClose={() => setAncora(null)}
            anchorOrigin={{ vertical: "bottom", horizontal: "left" }}
            slotProps={{
                backdrop: { sx: { backgroundColor: "transparent" } },
                paper: { id, role: "dialog", "aria-modal": true, "aria-labelledby": `${id}-titulo`,
                    sx: { width: 360, maxWidth: "calc(100vw - 32px)", p: 1.5, overflowWrap: "anywhere", overscrollBehavior: "contain" } },
            }}>
            <Stack direction="row" sx={{ alignItems: "center", justifyContent: "space-between", mb: 0.5 }}>
                <Typography component="h2" id={`${id}-titulo`} variant="subtitle2">Avisos e bloqueios</Typography>
                <IconButton size="small" aria-label="Fechar detalhes" onClick={() => setAncora(null)}>
                    <CloseRoundedIcon fontSize="small" />
                </IconButton>
            </Stack>
            <Stack component="ul" spacing={1} sx={{ listStyle: "none", m: 0, p: 0 }}>
                {pendencias.map(pendencia => <Box component="li" key={pendencia.codigo}>
                    <Typography variant="body2" sx={{ fontWeight: 700 }} color={pendencia.confirmavel ? "warning.main" : "error.main"}>
                        {pendencia.titulo}
                    </Typography>
                    <Typography variant="body2">{pendencia.descricao}</Typography>
                    {pendencia.orientacao && <Typography variant="body2" color="text.secondary">{pendencia.orientacao}</Typography>}
                </Box>)}
            </Stack>
            {pendencias.some(item => item.acao === "ATIVAR_LOJA") &&
                <Button size="small" sx={{ mt: 1 }} onClick={onAtivarLoja}>Voltar para ativar loja</Button>}
        </Popover>
    </>;
}

export default function ProdutosLojaVirtual({ loja, onVoltar }: { loja: LojaVirtual; onVoltar: () => void }) {
    const navigate = useNavigate();
    const mobile = useMediaQuery(useTheme().breakpoints.down("sm"));
    const [busca, setBusca] = useState("");
    const [filtros, setFiltros] = useState<{ page: number; size: number; busca: string; sort: string; situacao: SituacaoProdutosLoja }>({ page: 0, size: 25, busca: "", sort: "nome,asc", situacao: "TODOS" });
    const [dados, setDados] = useState<PaginaResponse<ProdutoLojaVirtual> | null>(null);
    const [resumo, setResumo] = useState<ResumoProdutosLojaVirtual | null>(null);
    const [carregando, setCarregando] = useState(true);
    const [erroConsulta, setErroConsulta] = useState("");
    const [erroOperacao, setErroOperacao] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [selecionados, setSelecionados] = useState<number[]>([]);
    const [executando, setExecutando] = useState(false);
    const emOperacao = useRef(false);
    const [retorno, setRetorno] = useState<{ publicar: boolean; itens: ResultadoExibido[] } | null>(null);
    const [confirmacao, setConfirmacao] = useState<{ produtoIds: number[]; produtos: ProdutoLojaVirtual[] } | null>(null);
    const [produtoRevisao, setProdutoRevisao] = useState<ProdutoLojaVirtual | null>(null);
    const [classificacaoRevisada, setClassificacaoRevisada] = useState<"PERMITIDO" | "RESTRITO">("PERMITIDO");
    const [justificativaRevisao, setJustificativaRevisao] = useState("");
    const [confirmouRevisao, setConfirmouRevisao] = useState(false);
    const [erroRevisao, setErroRevisao] = useState("");
    const [salvandoRevisao, setSalvandoRevisao] = useState(false);

    useEffect(() => {
        const timer = window.setTimeout(() => {
            setFiltros(anterior => anterior.busca === busca.trim() ? anterior : { ...anterior, busca: busca.trim(), page: 0 });
        }, 300);
        return () => window.clearTimeout(timer);
    }, [busca]);

    useEffect(() => {
        const controle = new AbortController();
        async function carregar() {
            setCarregando(true);
            setErroConsulta("");
            try {
                const [resultado, resumoAtualizado] = await Promise.all([
                    listarProdutosLojaVirtual(loja.id, filtros, controle.signal),
                    consultarResumoProdutosLojaVirtual(loja.id, controle.signal),
                ]);
                if (controle.signal.aborted) return;
                setDados(resultado);
                setResumo(resumoAtualizado);
                setSelecionados(anteriores => anteriores.filter(id => resultado.items.some(item => item.produtoId === id)));
                if (resultado.page > 0 && resultado.items.length === 0) {
                    setFiltros(anterior => ({ ...anterior, page: Math.max(0, resultado.totalPages - 1) }));
                }
            } catch (erro) {
                if (controle.signal.aborted) return;
                setDados(null);
                setResumo(null);
                setErroConsulta(mensagemLojaVirtual(erro, "Não foi possível carregar os produtos. Tente novamente."));
            } finally {
                if (!controle.signal.aborted) setCarregando(false);
            }
        }
        void carregar();
        return () => controle.abort();
    }, [loja.id, filtros, tentativa]);

    const linhas = dados?.items ?? [];
    const consultando = carregando || busca.trim() !== filtros.busca;
    const bloqueado = executando || consultando || Boolean(erroConsulta);

    function selecionar(id: number) {
        setSelecionados(anteriores => anteriores.includes(id) ? anteriores.filter(item => item !== id) : [...anteriores, id]);
    }

    function mudarPagina(page: number, size = filtros.size) {
        if (executando) return;
        setSelecionados([]);
        setFiltros(anterior => ({ ...anterior, page, size }));
    }

    function mudarSituacao(situacao: SituacaoProdutosLoja, alternar = false) {
        if (executando) return;
        setSelecionados([]);
        setFiltros(anterior => ({
            ...anterior, busca: busca.trim(), page: 0,
            situacao: alternar && anterior.situacao === situacao ? "TODOS" : situacao,
        }));
    }

    async function operar(ids: number[], publicar: boolean, lote: boolean, confirmarAvisos = false) {
        if (emOperacao.current || bloqueado || ids.length === 0) return;
        emOperacao.current = true;
        setExecutando(true);
        setErroOperacao("");
        setRetorno(null);
        try {
            const resultado = lote
                ? await alterarPublicacoesLojaVirtual(loja.id, ids, publicar, confirmarAvisos)
                : [await alterarPublicacaoLojaVirtual(loja.id, ids[0], publicar, confirmarAvisos)];
            const aguardandoConfirmacao = resultado.filter(item => item.motivo === "CONFIRMACAO_AVISOS_NECESSARIA");
            if (publicar && aguardandoConfirmacao.length > 0) {
                const aguardandoIds = aguardandoConfirmacao.map(item => item.produtoId);
                setConfirmacao({ produtoIds: aguardandoIds,
                    produtos: linhas.filter(item => aguardandoIds.includes(item.produtoId)) });
                setTentativa(anterior => anterior + 1);
                return;
            }
            setRetorno({ publicar, itens: resultado.map(item => ({ ...item,
                nome: linhas.find(linha => linha.produtoId === item.produtoId)?.nome ?? `Produto ${item.produtoId}` })) });
            const aprovados = new Set(resultado.filter(item => item.sucesso).map(item => item.produtoId));
            setSelecionados(anteriores => anteriores.filter(id => !aprovados.has(id)));
            setTentativa(anterior => anterior + 1);
        } catch (erro) {
            setErroOperacao(mensagemLojaVirtual(erro, "Não foi possível alterar a publicação. Atualize a lista antes de tentar novamente."));
        } finally {
            emOperacao.current = false;
            setExecutando(false);
        }
    }

    function publicarProduto(produto: ProdutoLojaVirtual) {
        if (produto.publicado) {
            void operar([produto.produtoId], false, false);
            return;
        }
        if (!produto.motivo && pendenciasDoProduto(produto).some(item => item.confirmavel)) {
            setConfirmacao({ produtoIds: [produto.produtoId], produtos: [produto] });
            return;
        }
        void operar([produto.produtoId], true, false);
    }

    function publicarSelecionados() {
        const produtosParaPublicar = linhas.filter(item => selecionados.includes(item.produtoId) && !item.publicado);
        const publicaveis = produtosParaPublicar.filter(item => !item.motivo);
        if (publicaveis.length === 0) {
            void operar(produtosParaPublicar.map(item => item.produtoId), true, produtosParaPublicar.length > 1);
            return;
        }
        if (publicaveis.some(item => pendenciasDoProduto(item).some(pendencia => pendencia.confirmavel))) {
            setConfirmacao({ produtoIds: publicaveis.map(item => item.produtoId), produtos: publicaveis });
            return;
        }
        void operar(produtosParaPublicar.map(item => item.produtoId), true, produtosParaPublicar.length > 1);
    }

    function editarCadastro(produtoId: number) {
        navigate("/produtos", { state: { abrirProdutoId: produtoId, retornarParaLojaId: loja.id } });
    }

    async function salvarRevisaoClassificacao() {
        if (!produtoRevisao || !confirmouRevisao || justificativaRevisao.trim().length < 20 || salvandoRevisao) return;
        setSalvandoRevisao(true);
        setErroRevisao("");
        try {
            await revisarClassificacaoOnlineLojaVirtual(loja.id, produtoRevisao.produtoId, {
                classificacao: classificacaoRevisada,
                justificativa: justificativaRevisao.trim(),
            });
            setProdutoRevisao(null);
            setJustificativaRevisao("");
            setConfirmouRevisao(false);
            setTentativa(anterior => anterior + 1);
        } catch (erro) {
            setErroRevisao(mensagemLojaVirtual(erro, "Não foi possível salvar a revisão. Verifique sua permissão e tente novamente."));
        } finally {
            setSalvandoRevisao(false);
        }
    }

    const selecionarTodos = <Checkbox
        checked={linhas.length > 0 && selecionados.length === linhas.length}
        indeterminate={selecionados.length > 0 && selecionados.length < linhas.length}
        disabled={bloqueado || linhas.length === 0}
        slotProps={{ input: { "aria-label": "Selecionar produtos desta página" } }}
        onChange={(_, marcado) => setSelecionados(marcado ? linhas.map(item => item.produtoId) : [])}
    />;

    function selecao(produto: ProdutoLojaVirtual) {
        return <Checkbox checked={selecionados.includes(produto.produtoId)} disabled={bloqueado}
            slotProps={{ input: { "aria-label": `Selecionar ${produto.nome}` } }}
            onChange={() => selecionar(produto.produtoId)} />;
    }

    function estado(produto: ProdutoLojaVirtual) {
        const pendencias = pendenciasDoProduto(produto);
        return <Stack spacing={0.5} sx={{ alignItems: "flex-start" }}>
            <Chip size="small" label={produto.publicado ? "Publicado" : "Não publicado"}
                sx={produto.publicado
                    ? { bgcolor: "success.light", color: "success.main" }
                    : { bgcolor: "action.hover", color: "text.secondary" }} />
            {pendencias.length > 0
                ? <PendenciasProduto produto={produto} pendencias={pendencias} onAtivarLoja={onVoltar} />
                : null}
        </Stack>;
    }

    function comercial(produto: ProdutoLojaVirtual) {
        return <Stack spacing={0.25}>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>{produto.precoVenda != null ? produto.precoVenda.toLocaleString("pt-BR", { style: "currency", currency: "BRL" }) : "Preço não informado"}</Typography>
            <Typography variant="caption" color="text.secondary">{textoDisponibilidade(produto)}</Typography>
        </Stack>;
    }

    function estoque(produto: ProdutoLojaVirtual) {
        const indisponivel = produto.disponibilidade?.disponibilidade === "SOLD_OUT";
        return <Typography variant="body2" sx={{ color: indisponivel ? "warning.main" : "text.secondary" }}>{textoDisponibilidade(produto)}</Typography>;
    }

    function textoDisponibilidade(produto: ProdutoLojaVirtual) {
        const estadoAtual = produto.disponibilidade?.disponibilidade;
        if (produto.motivo) return "Não avaliada";
        if (estadoAtual === "UNCONTROLLED") return "Estoque não controlado";
        if (estadoAtual === "SOLD_OUT") return "Sem saldo disponível";
        if (estadoAtual === "AVAILABLE") {
            return typeof produto.disponibilidade?.quantidadeMaxima === "number"
                ? `${produto.disponibilidade.quantidadeMaxima} disponíveis` : "Disponível";
        }
        if (typeof produto.disponibilidade?.quantidadeMaxima === "number") {
            return `${produto.disponibilidade.quantidadeMaxima} disponíveis`;
        }
        return produto.disponibilidade?.elegibilidade?.motivo ? "Não avaliada" : "Não informada pelo ERP";
    }

    function identificacao(produto: ProdutoLojaVirtual) {
        return <Box sx={{ minWidth: 0 }}>
            <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: "normal", overflowWrap: "anywhere" }}>{produto.nome}</Typography>
            <Typography variant="caption" color="text.secondary" sx={{ display: "block", whiteSpace: "normal", overflowWrap: "anywhere" }}>{[produto.codigoInterno || produto.codigoBarras, produto.unidadeMedida].filter(Boolean).join(" · ")}</Typography>
        </Box>;
    }

    function imagem(produto: ProdutoLojaVirtual) {
        return <Avatar variant="rounded" src={produto.imagemUrl ?? undefined} alt={produto.imagemUrl ? `Imagem de ${produto.nome}` : ""}
            slotProps={{ img: { onError: evento => { evento.currentTarget.style.display = "none"; } } }}
            sx={{ width: 48, height: 48, flexShrink: 0, bgcolor: "action.hover", color: "text.secondary" }}>
            <ImageNotSupportedOutlinedIcon fontSize="small" />
        </Avatar>;
    }

    function acao(produto: ProdutoLojaVirtual) {
        const avisos = pendenciasDoProduto(produto);
        const precisaEditar = avisos.some(item => item.acao === "EDITAR_PRODUTO");
        const precisaRevisar = avisos.some(item => item.acao === "REVISAR_CLASSIFICACAO");
        const possuiBloqueio = Boolean(produto.motivo) || avisos.some(item => !item.confirmavel);
        return <Stack direction={{ xs: "column", sm: "row" }} spacing={0.5} sx={{ alignItems: { xs: "stretch", sm: "center" }, justifyContent: "flex-end", flexWrap: "wrap" }}>
            {produto.publicado ? <Button size="small" color="inherit" aria-label={`Despublicar ${produto.nome}`} disabled={bloqueado} onClick={() => publicarProduto(produto)}>Despublicar</Button>
                : possuiBloqueio ? null : <Button size="small" aria-label={`${avisos.some(item => item.confirmavel) ? "Publicar mesmo assim" : "Publicar"} ${produto.nome}`} variant={avisos.some(item => item.confirmavel) ? "outlined" : "contained"}
                    sx={avisos.some(item => item.confirmavel) ? { "&&:not(.Mui-disabled)": { color: "text.primary", borderColor: "text.secondary" } } : undefined}
                    disabled={bloqueado} onClick={() => publicarProduto(produto)}>
                    {avisos.some(item => item.confirmavel) ? "Publicar mesmo assim" : "Publicar"}
                </Button>}
            {precisaEditar && <Button size="small" color="inherit" disabled={bloqueado} onClick={() => editarCadastro(produto.produtoId)}>Editar cadastro</Button>}
            {precisaRevisar && <Button size="small" color="inherit" disabled={bloqueado || obterSessao()?.perfil !== "ADMIN"} onClick={() => { setProdutoRevisao(produto); setErroRevisao(""); }}>
                {obterSessao()?.perfil === "ADMIN" ? "Revisar classificação" : "Revisão por ADMIN"}
            </Button>}
        </Stack>;
    }

    const colunas: Coluna<ProdutoLojaVirtual>[] = [
        { campo: "selecao", cabecalho: "Selecionar", largura: 48, conteudoCabecalho: selecionarTodos, render: (_, produto) => selecao(produto) },
        { campo: "nome", cabecalho: "Produto", largura: "28%", render: (_, produto) => <Stack direction="row" spacing={1.5} sx={{ alignItems: "center" }}>{imagem(produto)}{identificacao(produto)}</Stack> },
        { campo: "categoriaNome", cabecalho: "Categoria", render: (_, produto) => produto.categoriaNome || "Sem categoria" },
        { campo: "precoVenda", cabecalho: "Preço", render: (_, produto) => <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: "nowrap" }}>{produto.precoVenda == null ? "Não informado" : produto.precoVenda.toLocaleString("pt-BR", { style: "currency", currency: "BRL" })}</Typography> },
        { campo: "disponibilidade", cabecalho: "Disponibilidade", render: (_, produto) => estoque(produto) },
        { campo: "publicado", cabecalho: "Publicação", largura: 144, render: (_, produto) => estado(produto) },
        { campo: "acao", cabecalho: "Ação", largura: 172, alinhar: "right", render: (_, produto) => acao(produto) },
    ];
    const aprovados = retorno?.itens.filter(item => item.sucesso).length ?? 0;
    const rejeitados = (retorno?.itens.length ?? 0) - aprovados;
    const titulosVazios: Record<SituacaoProdutosLoja, string> = {
        TODOS: "Nenhum produto encontrado.",
        PUBLICADOS: "Nenhum produto publicado nesta loja.",
        NAO_PUBLICADOS: "Nenhum produto sem publicação nesta loja.",
        DISPONIVEIS: "Nenhum produto publicável agora.",
        PENDENTES: "Nenhum produto com aviso ou bloqueio.",
        SEM_IMAGEM: "Nenhum produto sem imagem.",
    };
    const vazio = {
        titulo: busca.trim() ? "Nenhum resultado para os filtros e a pesquisa aplicados." : titulosVazios[filtros.situacao],
        descricao: filtros.situacao === "DISPONIVEIS" && !busca.trim() ? "Produtos com avisos também podem ser publicados após confirmação." : undefined,
        acao: busca.trim() || filtros.situacao !== "TODOS" ? <Button onClick={() => { setBusca(""); setSelecionados([]); setFiltros(anterior => ({ ...anterior, busca: "", page: 0, situacao: "TODOS" })); }}>Limpar pesquisa e filtros</Button> : undefined,
    };
    return <>
        <LojaCabecalho titulo={`Produtos da ${loja.nome}`} descricao="Gerencie os produtos exibidos na sua loja virtual" onVoltar={onVoltar}
            acao={<Button color="inherit" startIcon={<ArrowBackRoundedIcon />} disabled={executando} onClick={onVoltar}>Voltar às lojas</Button>} />
        <LojaIndicadores itens={([

            { titulo: "Publicados", valor: resumo?.publicados ?? null, tipo: "produto", situacao: "PUBLICADOS" },
            { titulo: "Não publicados", valor: resumo?.naoPublicados ?? null, tipo: "loja", situacao: "NAO_PUBLICADOS" },
            { titulo: "Avisos e bloqueios", valor: resumo?.comAvisosOuBloqueios ?? null, tipo: "aviso", situacao: "PENDENTES" },
            { titulo: "Sem imagem", valor: resumo?.semImagem ?? null, tipo: "imagem", situacao: "SEM_IMAGEM" },
        ] as const).map(({ situacao, ...item }) => ({
            ...item, selecionado: filtros.situacao === situacao, disabled: executando,
            onClick: () => mudarSituacao(situacao, true),
        }))} />
        {!loja.ativo && <Alert severity="warning">Loja inativa: novas publicações estão bloqueadas. Volte à lista de lojas para reativá-la.</Alert>}
        <Stack spacing={1}>
        <Box sx={{ width: "100%" }}>
            <CampoTexto label="Pesquisar produtos" name="buscaProdutosLoja" autoComplete="off" fullWidth size="small"
                slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchRoundedIcon fontSize="small" /></InputAdornment> } }}
                sx={{ "& .MuiInputLabel-root:not(.Mui-focused)": { color: "text.secondary" } }}
                placeholder="Nome, código interno ou código de barras…" value={busca} disabled={executando}
                onChange={evento => { setBusca(evento.target.value); setSelecionados([]); }} />
        </Box>
        <Stack direction="row" spacing={0.5} role="group" aria-label="Visualização dos produtos">
            {([["TODOS", "Todos"], ["DISPONIVEIS", "Publicáveis"]] as const).map(([situacao, titulo]) => (
                <Button key={situacao} size="small" aria-pressed={filtros.situacao === situacao} disabled={executando}
                    color="inherit" sx={filtros.situacao === situacao ? { bgcolor: "action.selected", fontWeight: 700 } : undefined}
                    onClick={() => mudarSituacao(situacao)}>{titulo}</Button>
            ))}
        </Stack>
        </Stack>
        {selecionados.length > 0 && <Stack role="region" aria-label="Ações dos produtos selecionados" direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { xs: "stretch", sm: "center" }, p: 1.5, bgcolor: "action.hover", borderRadius: 1, flexWrap: "wrap" }}>
            <Box sx={{ display: "flex", alignItems: "center", flex: 1 }}>
                <Typography variant="body2">{selecionados.length} {selecionados.length === 1 ? "selecionado" : "selecionados"} · página atual</Typography>
            </Box>
            {linhas.some(item => selecionados.includes(item.produtoId) && !item.publicado) && <Button variant="contained" disabled={bloqueado}
                onClick={publicarSelecionados}>Publicar selecionados</Button>}
            {linhas.some(item => selecionados.includes(item.produtoId) && item.publicado) && <Button variant="outlined" disabled={bloqueado}
                onClick={() => void operar(selecionados, false, true)}>Despublicar selecionados</Button>}
            <Button disabled={executando} onClick={() => setSelecionados([])}>Limpar seleção</Button>
        </Stack>}
        {executando && <Typography role="status" variant="body2">Atualizando publicações…</Typography>}
        {erroOperacao && <Alert severity="error" onClose={() => setErroOperacao("")}>{erroOperacao}</Alert>}
        {retorno && <Paper variant="outlined" sx={{ p: 2 }}>
            <Alert severity={rejeitados ? aprovados ? "warning" : "error" : "success"} onClose={() => setRetorno(null)}>
                {aprovados} {retorno.publicar ? aprovados === 1 ? "publicado" : "publicados" : aprovados === 1 ? "despublicado" : "despublicados"}; {rejeitados} {rejeitados === 1 ? "rejeitado" : "rejeitados"}.
            </Alert>
            <Box component="ul" aria-label="Resultado das publicações" sx={{ my: 1, pl: 2.5, maxHeight: 260, overflowY: "auto", overflowWrap: "anywhere" }}>
                {retorno.itens.map(item => <Typography component="li" variant="body2" key={item.produtoId} sx={{ py: 0.5 }}>
                    <strong>{item.nome}</strong>{" — "}{item.sucesso
                        ? item.alterado ? item.publicado ? "Publicado." : "Despublicado." : item.publicado ? "Já estava publicado." : "Já estava despublicado."
                        : item.motivo ? explicarMotivo(item.motivo) : "Operação recusada pelo servidor."}
                </Typography>)}
            </Box>
        </Paper>}
        {erroConsulta ? <Alert severity="error" action={<Button color="inherit" disabled={executando}
                onClick={() => setTentativa(anterior => anterior + 1)}>Tentar novamente</Button>}>
                {erroConsulta}{retorno && " O resultado da operação está acima. Tente atualizar a lista antes de fazer outra alteração."}
            </Alert>
            : mobile ? <>
                {!consultando && linhas.length > 0 && <Box>{selecionarTodos}<Typography component="span" variant="body2">Selecionar página atual</Typography></Box>}
                {consultando ? <LoadingState mensagem="Carregando produtos…" /> : linhas.length === 0 ? <EmptyState {...vazio} />
                    : <Stack spacing={1}>{linhas.map(produto => <Paper variant="outlined" key={produto.produtoId} sx={{ ...lojaTabelaSx, p: 1.5 }}>
                        <Stack direction="row" spacing={1} sx={{ alignItems: "center" }}>
                            {selecao(produto)}{imagem(produto)}{identificacao(produto)}
                        </Stack>
                        <Box sx={{ mt: 1 }}>{comercial(produto)}</Box>
                        <Typography variant="caption" color="text.secondary">{produto.categoriaNome || "Sem categoria"}</Typography>
                        <Stack direction="row" spacing={1} sx={{ alignItems: "flex-start", justifyContent: "space-between", mt: 1 }}>
                            {estado(produto)}{acao(produto)}
                        </Stack>
                    </Paper>)}</Stack>}
                <TablePagination component="div" count={dados?.totalItems ?? 0} page={filtros.page} rowsPerPage={filtros.size}
                    rowsPerPageOptions={[10, 25, 50]} labelRowsPerPage="Por página" sx={{ "& .MuiTablePagination-toolbar": { flexWrap: "wrap", px: 0 } }}
                    onPageChange={(_, page) => mudarPagina(page)} onRowsPerPageChange={evento => mudarPagina(0, Number(evento.target.value))} />
            </> : <AppTable colunas={colunas} linhas={linhas} obterChaveLinha={produto => produto.produtoId}
                carregando={consultando} minWidth={800} vazio={vazio} sx={{ ...lojaTabelaSx, "& td": { py: 1, fontSize: 14, whiteSpace: "normal", overflowWrap: "anywhere" } }}
                paginacao={{ pagina: filtros.page, linhasPorPagina: filtros.size, total: dados?.totalItems ?? 0,
                    onPageChange: page => mudarPagina(page), onRowsPerPageChange: size => mudarPagina(0, size), opcoesLinhasPorPagina: [10, 25, 50] }} />}
        <Dialog open={Boolean(confirmacao)} onClose={() => !executando && setConfirmacao(null)} fullWidth maxWidth="sm" aria-labelledby="confirmar-publicacao-titulo">
            <DialogTitle id="confirmar-publicacao-titulo">Confirmar publicação com avisos</DialogTitle>
            <DialogContent dividers>
                <DialogContentText sx={{ mb: 2 }}>
                    Estes avisos não bloqueiam a publicação. Confirme apenas depois de revisar como a vitrine ficará.
                </DialogContentText>
                <Stack spacing={2}>
                    {confirmacao?.produtos.map(produto => {
                        const avisos = pendenciasDoProduto(produto).filter(item => item.confirmavel);
                        if (avisos.length === 0) return null;
                        return <Box key={produto.produtoId}>
                            <Typography variant="subtitle2" sx={{ overflowWrap: "anywhere" }}>{produto.nome}</Typography>
                            <Box component="ul" sx={{ mt: 0.5, mb: 0, pl: 2.5 }}>
                                {avisos.map((item, indice) => <Box component="li" key={`${item.codigo}-${indice}`} sx={{ mb: 0.75 }}>
                                    <Typography variant="body2" sx={{ fontWeight: 600 }}>{item.titulo}</Typography>
                                    <Typography variant="body2" color="text.secondary">{item.descricao} {item.orientacao}</Typography>
                                </Box>)}
                            </Box>
                        </Box>;
                    })}
                </Stack>
            </DialogContent>
            <DialogActions sx={{ flexWrap: "wrap", px: 3, py: 2 }}>
                <Button disabled={executando} onClick={() => setConfirmacao(null)}>Cancelar</Button>
                {confirmacao?.produtos.some(produto => pendenciasDoProduto(produto).some(item => item.confirmavel && item.acao === "EDITAR_PRODUTO")) &&
                    <Button disabled={executando} onClick={() => { const produto = confirmacao.produtos.find(item => pendenciasDoProduto(item).some(p => p.confirmavel && p.acao === "EDITAR_PRODUTO")); setConfirmacao(null); if (produto) editarCadastro(produto.produtoId); }}>Editar cadastro</Button>}
                <Button variant="contained" disabled={executando || !confirmacao} onClick={() => {
                    if (!confirmacao) return;
                    const pendente = confirmacao;
                    setConfirmacao(null);
                    void operar(pendente.produtoIds, true, pendente.produtoIds.length > 1, true);
                }}>Confirmar publicação</Button>
            </DialogActions>
        </Dialog>
        <Dialog open={Boolean(produtoRevisao)} onClose={() => !salvandoRevisao && setProdutoRevisao(null)} fullWidth maxWidth="sm" aria-labelledby="revisao-classificacao-titulo">
            <DialogTitle id="revisao-classificacao-titulo">Revisar classificação online</DialogTitle>
            <DialogContent dividers>
                <DialogContentText sx={{ mb: 1.5 }}>
                    {produtoRevisao?.nome}: o sinal automático pede conferência, mas não confirma uma proibição. Somente um ADMIN pode registrar a classificação e a justificativa.
                </DialogContentText>
                {erroRevisao && <Alert severity="error" sx={{ mb: 1.5 }}>{erroRevisao}</Alert>}
                <RadioGroup value={classificacaoRevisada} onChange={evento => setClassificacaoRevisada(evento.target.value as "PERMITIDO" | "RESTRITO")}>
                    <FormControlLabel value="PERMITIDO" control={<Radio />} label="Permitido para divulgação e venda online" />
                    <FormControlLabel value="RESTRITO" control={<Radio />} label="Restrito para divulgação ou venda online" />
                </RadioGroup>
                <TextField fullWidth multiline minRows={3} maxRows={6} label="Justificativa da revisão"
                    value={justificativaRevisao} onChange={evento => setJustificativaRevisao(evento.target.value)}
                    helperText={`${justificativaRevisao.trim().length}/1000; informe pelo menos 20 caracteres.`}
                    slotProps={{ htmlInput: { maxLength: 1000 } }} sx={{ mt: 1.5 }} />
                <FormControlLabel sx={{ mt: 1 }} control={<Checkbox checked={confirmouRevisao} onChange={evento => setConfirmouRevisao(evento.target.checked)} />}
                    label="Confirmo que revisei a classificação do produto e registrei a justificativa." />
            </DialogContent>
            <DialogActions sx={{ px: 3, py: 2 }}>
                <Button disabled={salvandoRevisao} onClick={() => setProdutoRevisao(null)}>Cancelar</Button>
                <Button variant="contained" disabled={salvandoRevisao || !confirmouRevisao || justificativaRevisao.trim().length < 20}
                    onClick={() => void salvarRevisaoClassificacao()}>{salvandoRevisao ? "Salvando…" : "Salvar classificação"}</Button>
            </DialogActions>
        </Dialog>
    </>;
}
