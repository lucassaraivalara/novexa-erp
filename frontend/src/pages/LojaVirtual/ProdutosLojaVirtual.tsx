import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import ImageNotSupportedOutlinedIcon from "@mui/icons-material/ImageNotSupportedOutlined";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { Alert, Avatar, Box, Button, Checkbox, Chip, Collapse, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, FormControlLabel, InputAdornment, MenuItem, Paper, Radio, RadioGroup, Stack, TablePagination, Tab, Tabs, TextField, Typography, useMediaQuery, useTheme } from "@mui/material";
import { LojaCabecalho, LojaIndicadores } from "./LojaVirtualVisual";
import { lojaTabelaSx } from "./lojaTabelaSx";
import AppTable, { type Coluna } from "../../components/ui/AppTable";
import CampoTexto from "../../components/ui/CampoTexto";
import LoadingState from "../../components/ui/LoadingState";
import EmptyState from "../../components/ui/EmptyState";
import { alterarPublicacaoLojaVirtual, alterarPublicacoesLojaVirtual, consultarResumoProdutosLojaVirtual, listarProdutosLojaVirtual, mensagemLojaVirtual, revisarClassificacaoOnlineLojaVirtual } from "../../services/lojaVirtualService";
import type { LojaVirtual, PendenciaPublicacaoLoja, ProdutoLojaVirtual, ResultadoPublicacaoLoja, ResumoProdutosLojaVirtual } from "../../types/lojaVirtual";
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
                : "A API ainda não enviou o detalhamento estruturado. Atualize a lista após a atualização do servidor.",
        acao: lojaInativa ? "ATIVAR_LOJA" : classificacaoPendente ? "REVISAR_CLASSIFICACAO" : "NENHUMA",
        confirmavel: false,
    }];
}

const categoriasPendencia: Record<PendenciaPublicacaoLoja["categoria"], string> = {
    CADASTRO: "Cadastro",
    COMERCIAL: "Condição comercial",
    RESTRICAO: "Regra de publicação",
    LOJA: "Loja",
};

function PendenciasProduto({ produto, onEditar, onAtivarLoja }: {
    produto: ProdutoLojaVirtual;
    onEditar: (produtoId: number) => void;
    onAtivarLoja: () => void;
}) {
    const [expandido, setExpandido] = useState(false);
    const pendencias = pendenciasDoProduto(produto);
    if (!pendencias.length) return null;
    const podeEditar = pendencias.some(pendencia => pendencia.acao === "EDITAR_PRODUTO");
    const precisaAtivarLoja = pendencias.some(pendencia => pendencia.acao === "ATIVAR_LOJA");
    const bloqueios = pendencias.filter(pendencia => !pendencia.confirmavel);
    const avisos = pendencias.filter(pendencia => pendencia.confirmavel);
    const idDetalhes = `pendencias-produto-${produto.produtoId}`;

    return <Box sx={{ minWidth: 0 }}>
        <Button size="small" color="warning" sx={{ px: 0, minWidth: 0 }}
            aria-expanded={expandido} aria-controls={idDetalhes}
            aria-label={avisos.length === 0
                ? `Ver ${bloqueios.length} ${bloqueios.length === 1 ? "impedimento" : "impedimentos"} de ${produto.nome}`
                : `Ver ${bloqueios.length} bloqueios e ${avisos.length} avisos de ${produto.nome}`}
            onClick={() => setExpandido(valor => !valor)}>
            {bloqueios.length > 0
                ? `${bloqueios.length} bloqueio${bloqueios.length === 1 ? "" : "s"}${avisos.length > 0 ? ` e ${avisos.length} aviso${avisos.length === 1 ? "" : "s"}` : ""}`
                : `${avisos.length} aviso${avisos.length === 1 ? "" : "s"}`}
        </Button>
        <Collapse in={expandido} unmountOnExit>
            <Stack id={idDetalhes} role="list" aria-label={`Detalhes dos impedimentos de ${produto.nome}`} spacing={1.5} sx={{ mt: 1 }}>
                {pendencias.map((pendencia, indice) => <Box role="listitem" key={`${pendencia.codigo}-${indice}`}>
                    <Stack direction={{ xs: "column", sm: "row" }} spacing={0.5} sx={{ alignItems: { sm: "center" }, mb: 0.5 }}>
                        <Typography variant="body2" sx={{ fontWeight: 700, flex: 1 }}>{pendencia.titulo}</Typography>
                        <Chip size="small" variant="outlined" label={categoriasPendencia[pendencia.categoria]} />
                        {pendencia.confirmavel && <Chip size="small" color="warning" variant="outlined" label="Aviso confirmável" />}
                    </Stack>
                    <Typography variant="body2">{pendencia.descricao}</Typography>
                    {(pendencia.camposResponsaveis ?? []).length > 0 && <Typography variant="body2" sx={{ mt: 0.5 }}>
                        <strong>Condição encontrada:</strong> {(pendencia.camposResponsaveis ?? []).join(" · ")}
                    </Typography>}
                    <Typography variant="body2" sx={{ mt: 0.5 }}><strong>Como resolver:</strong> {pendencia.orientacao}</Typography>
                </Box>)}
            </Stack>
            {(podeEditar || precisaAtivarLoja) && <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ mt: 1 }}>
                {podeEditar && <Button size="small" startIcon={<EditOutlinedIcon />} onClick={() => onEditar(produto.produtoId)}>Editar produto</Button>}
                {precisaAtivarLoja && <Button size="small" startIcon={<ArrowBackRoundedIcon />} onClick={onAtivarLoja}>Voltar para ativar loja</Button>}
            </Stack>}
        </Collapse>
    </Box>;
}

export default function ProdutosLojaVirtual({ loja, onVoltar }: { loja: LojaVirtual; onVoltar: () => void }) {
    const navigate = useNavigate();
    const mobile = useMediaQuery(useTheme().breakpoints.down("sm"));
    const [busca, setBusca] = useState("");
    const [filtros, setFiltros] = useState<{ page: number; size: number; busca: string; sort: string; situacao: "TODOS" | "PUBLICADOS" | "DISPONIVEIS" | "PENDENTES" }>({ page: 0, size: 25, busca: "", sort: "nome,asc", situacao: "TODOS" });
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

    function mudarSituacao(valor: string | null) {
        if (!valor || executando) return;
        setSelecionados([]);
        setFiltros(anterior => ({ ...anterior, page: 0, situacao: valor as typeof anterior.situacao }));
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
            <Chip size="small" variant="filled" color={produto.publicado ? "success" : "default"}
                label={produto.publicado ? "Publicado" : "Não publicado"} />
            {pendencias.length > 0
                ? <PendenciasProduto produto={produto} onEditar={editarCadastro} onAtivarLoja={onVoltar} />
                : !produto.publicado && <Typography variant="caption" color="text.secondary">Sem impedimentos; pronto para publicar.</Typography>}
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
        if (produto.motivo === "CLASSIFICACAO_PENDENTE") {
            return "Não avaliada para venda: a classificação precisa de revisão";
        }
        if (produto.motivo === "PRODUTO_RESTRITO") {
            return "Venda online restrita pela classificação revisada";
        }
        if (produto.motivo) return "Não avaliada para venda: corrija o bloqueio indicado";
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
            <ImageNotSupportedOutlinedIcon fontSize="small" aria-label={`Sem imagem para ${produto.nome}`} />
        </Avatar>;
    }

    function acao(produto: ProdutoLojaVirtual) {
        const avisos = pendenciasDoProduto(produto);
        const precisaEditar = avisos.some(item => item.acao === "EDITAR_PRODUTO");
        const precisaRevisar = avisos.some(item => item.acao === "REVISAR_CLASSIFICACAO");
        const possuiBloqueio = Boolean(produto.motivo) || avisos.some(item => !item.confirmavel);
        return <Stack direction={{ xs: "column", sm: "row" }} spacing={0.5} sx={{ alignItems: { xs: "stretch", sm: "center" }, justifyContent: "flex-end", flexWrap: "wrap" }}>
            {produto.publicado ? <Button size="small" aria-label={`Despublicar ${produto.nome}`} disabled={bloqueado} onClick={() => publicarProduto(produto)}>Despublicar</Button>
                : possuiBloqueio ? null : <Button size="small" aria-label={`${avisos.some(item => item.confirmavel) ? "Publicar mesmo assim" : "Publicar"} ${produto.nome}`} variant={avisos.some(item => item.confirmavel) ? "outlined" : "contained"}
                    disabled={bloqueado} onClick={() => publicarProduto(produto)}>
                    {avisos.some(item => item.confirmavel) ? "Publicar mesmo assim" : "Publicar"}
                </Button>}
            {precisaEditar && <Button size="small" disabled={bloqueado} onClick={() => editarCadastro(produto.produtoId)}>Editar cadastro</Button>}
            {precisaRevisar && <Button size="small" disabled={bloqueado || obterSessao()?.perfil !== "ADMIN"} onClick={() => { setProdutoRevisao(produto); setErroRevisao(""); }}>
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
        { campo: "publicado", cabecalho: "Publicação", render: (_, produto) => estado(produto) },
        { campo: "acao", cabecalho: "Ação", alinhar: "right", render: (_, produto) => acao(produto) },
    ];
    const aprovados = retorno?.itens.filter(item => item.sucesso).length ?? 0;
    const rejeitados = (retorno?.itens.length ?? 0) - aprovados;
    const titulosVazios = { TODOS: "Nenhum produto encontrado.", PUBLICADOS: "Nenhum produto publicado nesta loja.", DISPONIVEIS: "Nenhum produto publicável agora.", PENDENTES: "Nenhum produto com aviso ou bloqueio." };
    const vazio = {
        titulo: busca.trim() ? "Nenhum resultado para os filtros e a pesquisa aplicados." : titulosVazios[filtros.situacao],
        descricao: filtros.situacao === "DISPONIVEIS" && !busca.trim() ? "Produtos com avisos também podem ser publicados após confirmação." : undefined,
        acao: busca.trim() || filtros.situacao !== "TODOS" ? <Button onClick={() => { setBusca(""); setSelecionados([]); setFiltros(anterior => ({ ...anterior, busca: "", page: 0, situacao: "TODOS" })); }}>Limpar pesquisa e filtros</Button> : undefined,
    };
    return <>
        <LojaCabecalho titulo={`Produtos da ${loja.nome}`} descricao="Gerencie os produtos exibidos na sua loja virtual" onVoltar={onVoltar}
            acao={<Button startIcon={<ArrowBackRoundedIcon />} disabled={executando} onClick={onVoltar}>Voltar às lojas</Button>} />
        <LojaIndicadores itens={[
            { titulo: "Publicados", valor: resumo?.publicados ?? null, detalhe: "Publicação ativa nesta loja", tipo: "produto" },
            { titulo: "Não publicados", valor: resumo?.naoPublicados ?? null, detalhe: "Inclui itens com avisos e bloqueios", tipo: "loja" },
            { titulo: "Atenção", valor: resumo?.comAvisosOuBloqueios ?? null, detalhe: "Avisos confirmáveis ou revisão necessária", tipo: "aviso" },
            { titulo: "Sem imagem", valor: resumo?.semImagem ?? null, detalhe: "A vitrine usa o fallback visual", tipo: "imagem" },
        ]} />
        {!loja.ativo && <Alert severity="warning">Loja inativa: novas publicações estão bloqueadas. Volte à lista de lojas para reativá-la.</Alert>}
        <Paper variant="outlined" sx={{ borderRadius: 2, overflow: "hidden" }}>
        <Stack direction={{ xs: "column", md: "row" }} spacing={2} sx={{ p: 2 }}>
        <Box sx={{ width: "100%", flex: 1 }}>
            <CampoTexto label="Pesquisar produtos" name="buscaProdutosLoja" autoComplete="off" fullWidth size="small"
                slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchRoundedIcon fontSize="small" /></InputAdornment> } }}
                placeholder="Nome, código interno ou código de barras" value={busca} disabled={executando}
                onChange={evento => { setBusca(evento.target.value); setSelecionados([]); }} />
        </Box>
        <CampoTexto select size="small" label="Situação da publicação" value={filtros.situacao} disabled={executando} sx={{ minWidth: { md: 230 } }} onChange={evento => mudarSituacao(evento.target.value)}>
            <MenuItem value="TODOS">Todos</MenuItem><MenuItem value="PUBLICADOS">Publicados</MenuItem><MenuItem value="DISPONIVEIS">Publicáveis</MenuItem><MenuItem value="PENDENTES">Avisos e bloqueios</MenuItem>
        </CampoTexto>
        </Stack>
        <Tabs value={filtros.situacao} onChange={(_, valor) => mudarSituacao(valor)} variant="scrollable" scrollButtons="auto" allowScrollButtonsMobile aria-label="Filtrar situação dos produtos" sx={{ borderBottom: 1, borderColor: "divider", minWidth: 0, maxWidth: "100%" }}>
            <Tab value="TODOS" label="Todos" disabled={executando} /><Tab value="PUBLICADOS" label="Publicados" disabled={executando} /><Tab value="DISPONIVEIS" label="Publicáveis" disabled={executando} /><Tab value="PENDENTES" label="Avisos e bloqueios" disabled={executando} />
        </Tabs>
        </Paper>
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
                carregando={consultando} minWidth={900} vazio={vazio} sx={lojaTabelaSx}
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
                <Alert severity="info" sx={{ mt: 2 }}>
                    Sem fotografia, a loja mostra o fallback visual. Sem saldo, o item aparece esgotado e o checkout não aceita a compra até haver estoque.
                </Alert>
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
