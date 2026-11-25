import { useEffect, useRef, useState } from "react";
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import ImageNotSupportedOutlinedIcon from "@mui/icons-material/ImageNotSupportedOutlined";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import { Alert, Avatar, Box, Button, Checkbox, Chip, InputAdornment, MenuItem, Paper, Stack, TablePagination, Tab, Tabs, Typography, useMediaQuery, useTheme } from "@mui/material";
import { LojaCabecalho, LojaIndicadores } from "./LojaVirtualVisual";
import { lojaTabelaSx } from "./lojaTabelaSx";
import AppTable, { type Coluna } from "../../components/ui/AppTable";
import CampoTexto from "../../components/ui/CampoTexto";
import LoadingState from "../../components/ui/LoadingState";
import EmptyState from "../../components/ui/EmptyState";
import { alterarPublicacaoLojaVirtual, alterarPublicacoesLojaVirtual, listarProdutosLojaVirtual, mensagemLojaVirtual } from "../../services/lojaVirtualService";
import type { LojaVirtual, ProdutoLojaVirtual, ResultadoPublicacaoLoja } from "../../types/lojaVirtual";
import type { PaginaResponse } from "../../types/paginacao";

const motivos: Record<string, string> = {
    PRODUTO_INATIVO: "Produto inativo. Reative-o no cadastro antes de publicar.",
    PRECO_INVALIDO: "Preço inválido. Informe um preço de venda maior que zero no cadastro.",
    PRODUTO_COMPOSTO: "Kits e produtos compostos não podem ser publicados nesta etapa.",
    MODALIDADE_VENDA_FRACIONADA: "Produtos com venda fracionada não podem ser publicados nesta etapa.",
    MODALIDADE_VENDA_DESCONHECIDA: "Modalidade de venda não definida. Classifique o produto no cadastro.",
    LOJA_INATIVA: "Loja inativa. Ative a loja antes de publicar.",
    PRODUTO_NAO_ENCONTRADO: "Produto não encontrado. Atualize a lista antes de tentar novamente.",
};

function explicarMotivo(motivo: string) {
    return motivos[motivo] ?? "Operação recusada pelo servidor. Atualize a lista e tente novamente.";
}

type ResultadoExibido = ResultadoPublicacaoLoja & { nome: string };

export default function ProdutosLojaVirtual({ loja, onVoltar }: { loja: LojaVirtual; onVoltar: () => void }) {
    const mobile = useMediaQuery(useTheme().breakpoints.down("sm"));
    const [busca, setBusca] = useState("");
    const [filtros, setFiltros] = useState<{ page: number; size: number; busca: string; sort: string; situacao: "TODOS" | "PUBLICADOS" | "DISPONIVEIS" | "PENDENTES" }>({ page: 0, size: 25, busca: "", sort: "nome,asc", situacao: "TODOS" });
    const [dados, setDados] = useState<PaginaResponse<ProdutoLojaVirtual> | null>(null);
    const [carregando, setCarregando] = useState(true);
    const [erroConsulta, setErroConsulta] = useState("");
    const [erroOperacao, setErroOperacao] = useState("");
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
                const resultado = await listarProdutosLojaVirtual(loja.id, filtros, controle.signal);
                if (controle.signal.aborted) return;
                setDados(resultado);
                setSelecionados(anteriores => anteriores.filter(id => resultado.items.some(item => item.produtoId === id)));
                if (resultado.page > 0 && resultado.items.length === 0) {
                    setFiltros(anterior => ({ ...anterior, page: Math.max(0, resultado.totalPages - 1) }));
                }
            } catch (erro) {
                if (controle.signal.aborted) return;
                setDados(null);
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

    async function operar(ids: number[], publicar: boolean, lote: boolean) {
        if (emOperacao.current || bloqueado || ids.length === 0) return;
        emOperacao.current = true;
        setExecutando(true);
        setErroOperacao("");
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
        return <Stack spacing={0.5} sx={{ alignItems: "flex-start" }}>
            <Chip size="small" variant="filled" color={produto.publicado ? "success" : "default"}
                label={produto.publicado ? "Publicado" : "Não publicado"} />
            {produto.motivo && <Box component="details" sx={{ maxWidth: 300 }}><Typography component="summary" variant="body2" sx={{ cursor: "pointer", color: "warning.main" }}>Revisar cadastro</Typography><Typography variant="body2" sx={{ mt: 0.5 }}>{explicarMotivo(produto.motivo)}</Typography></Box>}
        </Stack>;
    }

    function comercial(produto: ProdutoLojaVirtual) {
        const saldo = produto.disponibilidade.disponibilidade;
        const estoque = saldo === "UNCONTROLLED" ? "Estoque não controlado" : saldo === "SOLD_OUT" ? "Sem saldo disponível" : typeof produto.disponibilidade.quantidadeMaxima === "number" ? `${produto.disponibilidade.quantidadeMaxima} disponíveis` : null;
        return <Stack spacing={0.25}>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>{produto.precoVenda != null ? produto.precoVenda.toLocaleString("pt-BR", { style: "currency", currency: "BRL" }) : "Preço não informado"}</Typography>
            {estoque && <Typography variant="caption" color="text.secondary">{estoque}</Typography>}
        </Stack>;
    }

    function estoque(produto: ProdutoLojaVirtual) {
        const saldo = produto.disponibilidade.disponibilidade;
        const texto = saldo === "UNCONTROLLED" ? "Não controlado" : saldo === "SOLD_OUT" ? "Sem estoque" : typeof produto.disponibilidade.quantidadeMaxima === "number" ? `${produto.disponibilidade.quantidadeMaxima} disponíveis` : "Não informado";
        return <Typography variant="body2" sx={{ color: saldo === "SOLD_OUT" ? "warning.main" : "text.secondary" }}>{texto}</Typography>;
    }

    function identificacao(produto: ProdutoLojaVirtual) {
        return <Box sx={{ minWidth: 0 }}>
            <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: "normal", overflowWrap: "anywhere" }}>{produto.nome}</Typography>
            <Typography variant="caption" color="text.secondary" sx={{ display: "block", whiteSpace: "normal", overflowWrap: "anywhere" }}>{[produto.codigoInterno || produto.codigoBarras, produto.modalidadeVenda === "INTEIRA" ? "Venda por unidade" : produto.modalidadeVenda === "FRACIONADA" ? "Venda fracionada" : null].filter(Boolean).join(" · ")}</Typography>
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
        if (!produto.publicado && produto.motivo) return null;
        return <Button size="small" disabled={bloqueado}
            aria-label={`${produto.publicado ? "Despublicar" : "Publicar"} ${produto.nome}`}
            onClick={() => void operar([produto.produtoId], !produto.publicado, false)}>
            {produto.publicado ? "Despublicar" : "Publicar"}
        </Button>;
    }

    const colunas: Coluna<ProdutoLojaVirtual>[] = [
        { campo: "selecao", cabecalho: "Selecionar", largura: 48, conteudoCabecalho: selecionarTodos, render: (_, produto) => selecao(produto) },
        { campo: "nome", cabecalho: "Produto", largura: "28%", render: (_, produto) => <Stack direction="row" spacing={1.5} sx={{ alignItems: "center" }}>{imagem(produto)}{identificacao(produto)}</Stack> },
        { campo: "categoriaNome", cabecalho: "Categoria", render: (_, produto) => produto.categoriaNome || "Sem categoria" },
        { campo: "precoVenda", cabecalho: "Preço", render: (_, produto) => <Typography variant="body2" sx={{ fontWeight: 600, whiteSpace: "nowrap" }}>{produto.precoVenda == null ? "Não informado" : produto.precoVenda.toLocaleString("pt-BR", { style: "currency", currency: "BRL" })}</Typography> },
        { campo: "disponibilidade", cabecalho: "Disponibilidade", render: (_, produto) => estoque(produto) },
        { campo: "publicado", cabecalho: "Publicação", render: (_, produto) => estado(produto) },
        { campo: "acao", cabecalho: "Ação", alinhar: "right", render: (_, produto) => <Stack sx={{ alignItems: "flex-end" }}>{acao(produto)}{produto.motivo && <Button size="small" href="/produtos">Abrir cadastro de produtos</Button>}</Stack> },
    ];
    const aprovados = retorno?.itens.filter(item => item.sucesso).length ?? 0;
    const rejeitados = (retorno?.itens.length ?? 0) - aprovados;
    const titulosVazios = { TODOS: "Nenhum produto encontrado.", PUBLICADOS: "Nenhum produto publicado nesta loja.", DISPONIVEIS: "Nenhum produto disponível para publicação.", PENDENTES: "Nenhum produto com pendências de cadastro." };
    const vazio = {
        titulo: busca.trim() ? "Nenhum resultado para os filtros e a pesquisa aplicados." : titulosVazios[filtros.situacao],
        descricao: filtros.situacao === "DISPONIVEIS" && !busca.trim() ? "Consulte a aba Revisar cadastro para regularizar as pendências." : undefined,
        acao: busca.trim() || filtros.situacao !== "TODOS" ? <Button onClick={() => { setBusca(""); setSelecionados([]); setFiltros(anterior => ({ ...anterior, busca: "", page: 0, situacao: "TODOS" })); }}>Limpar pesquisa e filtros</Button> : undefined,
    };
    const completa = !consultando && !erroConsulta && filtros.situacao === "TODOS" && !filtros.busca && dados?.totalItems === linhas.length;
    const totalPorSituacao = (situacao: typeof filtros.situacao) => {
        if (consultando || erroConsulta || filtros.busca) return null;
        if (situacao === filtros.situacao) return dados?.totalItems ?? null;
        if (!completa) return null;
        return linhas.filter(item => situacao === "PUBLICADOS" ? item.publicado : situacao === "PENDENTES" ? Boolean(item.disponibilidade.elegibilidade.motivo) : !item.publicado && !item.disponibilidade.elegibilidade.motivo).length;
    };

    return <>
        <LojaCabecalho titulo={`Produtos da ${loja.nome}`} descricao="Gerencie os produtos exibidos na sua loja virtual" onVoltar={onVoltar}
            acao={<Button startIcon={<ArrowBackRoundedIcon />} disabled={executando} onClick={onVoltar}>Voltar às lojas</Button>} />
        <LojaIndicadores itens={[
            { titulo: "Publicados", valor: totalPorSituacao("PUBLICADOS"), detalhe: "Publicação ativa nesta loja", tipo: "produto" },
            { titulo: "Prontos para publicar", valor: totalPorSituacao("DISPONIVEIS"), detalhe: "Elegíveis e ainda não publicados", tipo: "loja" },
            { titulo: "Revisar cadastro", valor: totalPorSituacao("PENDENTES"), detalhe: "Impedimentos de publicação", tipo: "aviso" },
            { titulo: "Sem imagem", valor: completa ? linhas.filter(item => !item.imagemUrl).length : null, detalhe: completa ? "Imagem não é obrigatória para publicar" : "Total não disponível nesta consulta", tipo: "imagem" },
        ]} />
        {!loja.ativo && <Alert severity="info">Loja inativa. É possível despublicar produtos; novas publicações serão validadas pelo servidor.</Alert>}
        <Paper variant="outlined" sx={{ borderRadius: 2, overflow: "hidden" }}>
        <Stack direction={{ xs: "column", md: "row" }} spacing={2} sx={{ p: 2 }}>
        <Box sx={{ width: "100%", flex: 1 }}>
            <CampoTexto label="Pesquisar produtos" name="buscaProdutosLoja" autoComplete="off" fullWidth size="small"
                slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchRoundedIcon fontSize="small" /></InputAdornment> } }}
                placeholder="Nome, código interno ou código de barras" value={busca} disabled={executando}
                onChange={evento => { setBusca(evento.target.value); setSelecionados([]); }} />
        </Box>
        <CampoTexto select size="small" label="Situação da publicação" value={filtros.situacao} disabled={executando} sx={{ minWidth: { md: 230 } }} onChange={evento => mudarSituacao(evento.target.value)}>
            <MenuItem value="TODOS">Todos</MenuItem><MenuItem value="PUBLICADOS">Publicados</MenuItem><MenuItem value="DISPONIVEIS">Prontos para publicar</MenuItem><MenuItem value="PENDENTES">Revisar cadastro</MenuItem>
        </CampoTexto>
        </Stack>
        <Tabs value={filtros.situacao} onChange={(_, valor) => mudarSituacao(valor)} variant="scrollable" scrollButtons="auto" allowScrollButtonsMobile aria-label="Filtrar situação dos produtos" sx={{ borderBottom: 1, borderColor: "divider", minWidth: 0, maxWidth: "100%" }}>
            <Tab value="TODOS" label="Todos" disabled={executando} /><Tab value="PUBLICADOS" label="Publicados" disabled={executando} /><Tab value="DISPONIVEIS" label="Prontos para publicar" disabled={executando} /><Tab value="PENDENTES" label="Revisar cadastro" disabled={executando} />
        </Tabs>
        </Paper>
        {selecionados.length > 0 && <Stack role="region" aria-label="Ações dos produtos selecionados" direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { xs: "stretch", sm: "center" }, p: 1.5, bgcolor: "action.hover", borderRadius: 1, flexWrap: "wrap" }}>
            <Box sx={{ display: "flex", alignItems: "center", flex: 1 }}>
                <Typography variant="body2">{selecionados.length} {selecionados.length === 1 ? "selecionado" : "selecionados"} · página atual</Typography>
            </Box>
            {linhas.some(item => selecionados.includes(item.produtoId) && !item.publicado) && <Button variant="contained" disabled={bloqueado}
                onClick={() => void operar(selecionados, true, true)}>Publicar selecionados</Button>}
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
                        {produto.motivo && <Button size="small" href="/produtos">Abrir cadastro de produtos</Button>}
                    </Paper>)}</Stack>}
                <TablePagination component="div" count={dados?.totalItems ?? 0} page={filtros.page} rowsPerPage={filtros.size}
                    rowsPerPageOptions={[10, 25, 50]} labelRowsPerPage="Por página" sx={{ "& .MuiTablePagination-toolbar": { flexWrap: "wrap", px: 0 } }}
                    onPageChange={(_, page) => mudarPagina(page)} onRowsPerPageChange={evento => mudarPagina(0, Number(evento.target.value))} />
            </> : <AppTable colunas={colunas} linhas={linhas} obterChaveLinha={produto => produto.produtoId}
                carregando={consultando} minWidth={900} vazio={vazio} sx={lojaTabelaSx}
                paginacao={{ pagina: filtros.page, linhasPorPagina: filtros.size, total: dados?.totalItems ?? 0,
                    onPageChange: page => mudarPagina(page), onRowsPerPageChange: size => mudarPagina(0, size), opcoesLinhasPorPagina: [10, 25, 50] }} />}
    </>;
}
