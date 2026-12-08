import { useEffect, useId, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import CloseRoundedIcon from "@mui/icons-material/CloseRounded";
import ImageNotSupportedOutlinedIcon from "@mui/icons-material/ImageNotSupportedOutlined";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { Alert, Avatar, Box, Button, Checkbox, Chip, IconButton, InputAdornment, Paper, Popover, Stack, TablePagination, Typography, useMediaQuery, useTheme } from "@mui/material";
import { LojaCabecalho, LojaIndicadores } from "./LojaVirtualVisual";
import { lojaTabelaSx } from "./lojaTabelaSx";
import AppTable, { type Coluna } from "../../components/ui/AppTable";
import CampoTexto from "../../components/ui/CampoTexto";
import LoadingState from "../../components/ui/LoadingState";
import EmptyState from "../../components/ui/EmptyState";
import { alterarPublicacaoLojaVirtual, alterarPublicacoesLojaVirtual, confirmarElegibilidadeOnline, consultarResumoProdutosLojaVirtual, listarProdutosLojaVirtual, mensagemLojaVirtual } from "../../services/lojaVirtualService";
import type { LojaVirtual, PendenciaPublicacaoLoja, ProdutoLojaVirtual, ResultadoPublicacaoLoja, ResumoProdutosLojaVirtual, SituacaoProdutosLoja } from "../../types/lojaVirtual";
import type { PaginaResponse } from "../../types/paginacao";

const motivos: Record<string, string> = {
    PRODUTO_INATIVO: "Produto inativo. Reative-o no cadastro antes de publicar.",
    PRECO_INVALIDO: "Preço inválido. Informe um preço de venda maior que zero no cadastro.",
    PRODUTO_COMPOSTO: "Kits e produtos compostos não podem ser publicados nesta etapa.",
    PRODUTO_RESTRITO_NCM: "O NCM cadastrado identifica um produto com oferta online proibida. Confira a classificação fiscal; a publicação permanece bloqueada enquanto ela estiver registrada.",
    PRODUTO_RESTRITO: "Este produto está sujeito a uma restrição de exposição neste canal e não pode ser publicado.",
    ELEGIBILIDADE_INDETERMINADA: "Ainda não há uma decisão de elegibilidade online para este produto.",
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
    const produtoRestrito = codigo === "PRODUTO_RESTRITO";
    const ncmRestrito = codigo === "PRODUTO_RESTRITO_NCM";
    return [{
        codigo,
        categoria: lojaInativa ? "LOJA" : "RESTRICAO",
        titulo: lojaInativa ? "Loja inativa" : produtoRestrito ? "Produto com restrição de exposição" : ncmRestrito ? "Comercialização online vedada para este NCM" : "Impedimento informado pelo ERP",
        descricao: lojaInativa ? "A loja está inativa e não aceita novas publicações." : explicarMotivo(codigo),
        camposResponsaveis: produtoRestrito ? ["Regra de exposição: produto restrito"] : [],
        orientacao: produtoRestrito
            ? "A edição do cadastro não remove esta restrição. Selecione outro produto autorizado para a loja."
            : ncmRestrito ? "Confira o NCM com orientação fiscal. Enquanto esse enquadramento estiver cadastrado, a publicação permanece bloqueada."
            : "",
        acao: lojaInativa ? "ATIVAR_LOJA" : ncmRestrito ? "EDITAR_PRODUTO" : "NENHUMA",
        informativo: false,
    }];
}

function ehInformativo(pendencia: PendenciaPublicacaoLoja): boolean {
    return pendencia.informativo ?? pendencia.confirmavel ?? false;
}

function PendenciasProduto({ produto, pendencias, onAtivarLoja, onConfirmarElegibilidade, disabled }: {
    produto: ProdutoLojaVirtual;
    pendencias: PendenciaPublicacaoLoja[];
    onAtivarLoja: () => void;
    onConfirmarElegibilidade: (produtoId: number) => void;
    disabled: boolean;
}) {
    const id = useId();
    const [ancora, setAncora] = useState<HTMLButtonElement | null>(null);
    const bloqueios = pendencias.filter(item => !ehInformativo(item)).length;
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
                    <Typography variant="body2" sx={{ fontWeight: 700 }} color={ehInformativo(pendencia) ? "warning.main" : "error.main"}>
                        {pendencia.titulo}
                    </Typography>
                    <Typography variant="body2">{pendencia.descricao}</Typography>
                    {pendencia.orientacao && <Typography variant="body2" color="text.secondary">{pendencia.orientacao}</Typography>}
                </Box>)}
            </Stack>
            {pendencias.some(item => item.acao === "ATIVAR_LOJA") &&
                <Button size="small" sx={{ mt: 1 }} onClick={onAtivarLoja}>Voltar para ativar loja</Button>}
            {pendencias.some(item => item.acao === "CONFIRMAR_ELEGIBILIDADE") &&
                <Button size="small" variant="contained" sx={{ mt: 1 }} disabled={disabled}
                    onClick={() => { setAncora(null); onConfirmarElegibilidade(produto.produtoId); }}>
                    Confirmar elegibilidade online
                </Button>}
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
    const [mensagemOperacao, setMensagemOperacao] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [selecionados, setSelecionados] = useState<number[]>([]);
    const [executando, setExecutando] = useState(false);
    const emOperacao = useRef(false);
    const [retorno, setRetorno] = useState<{ publicar: boolean; itens: ResultadoExibido[] } | null>(null);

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

    async function operar(ids: number[], publicar: boolean, lote: boolean) {
        if (emOperacao.current || bloqueado || ids.length === 0) return;
        emOperacao.current = true;
        setExecutando(true);
        setErroOperacao("");
        setMensagemOperacao("");
        setRetorno(null);
        try {
            const resultado = lote
                ? await alterarPublicacoesLojaVirtual(loja.id, ids, publicar)
                : [await alterarPublicacaoLojaVirtual(loja.id, ids[0], publicar)];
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
        if (produto.publicacaoAtiva ?? produto.publicado) {
            void operar([produto.produtoId], false, false);
            return;
        }
        void operar([produto.produtoId], true, false);
    }

    function publicarSelecionados() {
        const produtosParaPublicar = linhas.filter(item => selecionados.includes(item.produtoId) && !(item.publicacaoAtiva ?? item.publicado));
        void operar(produtosParaPublicar.map(item => item.produtoId), true, produtosParaPublicar.length > 1);
    }

    async function confirmarElegibilidade(produtoId: number) {
        if (emOperacao.current || bloqueado) return;
        emOperacao.current = true;
        setExecutando(true);
        setErroOperacao("");
        setMensagemOperacao("");
        setRetorno(null);
        try {
            const resultado = await confirmarElegibilidadeOnline(loja.id, produtoId);
            if (!resultado.sucesso || resultado.elegibilidadeOnline !== "APPROVED") {
                throw new Error("Não foi possível confirmar a elegibilidade online deste produto.");
            }
            setMensagemOperacao("Elegibilidade confirmada. A situação da publicação não foi alterada.");
            setTentativa(anterior => anterior + 1);
        } catch (erro) {
            setErroOperacao(mensagemLojaVirtual(erro, "Não foi possível confirmar a elegibilidade. Atualize a lista antes de tentar novamente."));
        } finally {
            emOperacao.current = false;
            setExecutando(false);
        }
    }

    function editarCadastro(produtoId: number) {
        navigate("/produtos", { state: { abrirProdutoId: produtoId, retornarParaLojaId: loja.id } });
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
        const publicacaoAtiva = produto.publicacaoAtiva ?? produto.publicado;
        const publicadoNoCatalogo = produto.publicado;
        return <Stack spacing={0.5} sx={{ alignItems: "flex-start" }}>
            <Chip size="small" label={publicadoNoCatalogo ? "Publicado" : "Não publicado"}
                sx={publicadoNoCatalogo
                    ? { bgcolor: "success.light", color: "success.main" }
                    : { bgcolor: "action.hover", color: "text.secondary" }} />
            {publicacaoAtiva && !publicadoNoCatalogo && <Typography variant="caption" color="warning.main">Vínculo ativo, fora do catálogo</Typography>}
            {pendencias.length > 0
                ? <PendenciasProduto produto={produto} pendencias={pendencias} onAtivarLoja={onVoltar}
                    onConfirmarElegibilidade={confirmarElegibilidade} disabled={bloqueado} />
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
        const publicacaoAtiva = produto.publicacaoAtiva ?? produto.publicado;
        const precisaEditar = avisos.some(item => item.acao === "EDITAR_PRODUTO");
        const possuiBloqueio = Boolean(produto.motivo) || avisos.some(item => !ehInformativo(item));
        return <Stack direction={{ xs: "column", sm: "row" }} spacing={0.5} sx={{ alignItems: { xs: "stretch", sm: "center" }, justifyContent: "flex-end", flexWrap: "wrap" }}>
            {publicacaoAtiva ? <Button size="small" color="inherit" aria-label={`Despublicar ${produto.nome}`} disabled={bloqueado} onClick={() => publicarProduto(produto)}>Despublicar</Button>
                : possuiBloqueio ? null : <Button size="small" aria-label={`Publicar ${produto.nome}`} variant="contained"
                    disabled={bloqueado} onClick={() => publicarProduto(produto)}>
                    Publicar
                </Button>}
            {precisaEditar && <Button size="small" color="inherit" disabled={bloqueado} onClick={() => editarCadastro(produto.produtoId)}>Editar cadastro</Button>}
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
        descricao: filtros.situacao === "DISPONIVEIS" && !busca.trim() ? "Avisos informativos não impedem a publicação quando os critérios operacionais são atendidos." : undefined,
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
            {linhas.some(item => selecionados.includes(item.produtoId) && !(item.publicacaoAtiva ?? item.publicado)) && <Button variant="contained" disabled={bloqueado}
                onClick={publicarSelecionados}>Publicar selecionados</Button>}
            {linhas.some(item => selecionados.includes(item.produtoId) && (item.publicacaoAtiva ?? item.publicado)) && <Button variant="outlined" disabled={bloqueado}
                onClick={() => void operar(selecionados, false, true)}>Despublicar selecionados</Button>}
            <Button disabled={executando} onClick={() => setSelecionados([])}>Limpar seleção</Button>
        </Stack>}
        {executando && <Typography role="status" variant="body2">Atualizando publicações…</Typography>}
        {erroOperacao && <Alert severity="error" onClose={() => setErroOperacao("")}>{erroOperacao}</Alert>}
        {mensagemOperacao && <Alert severity="success" onClose={() => setMensagemOperacao("")}>{mensagemOperacao}</Alert>}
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
    </>;
}
