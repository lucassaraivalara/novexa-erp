import { useCallback, useEffect, useState } from "react";
import axios from "axios";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import AssignmentReturnRoundedIcon from "@mui/icons-material/AssignmentReturnRounded";
import TaskAltRoundedIcon from "@mui/icons-material/TaskAltRounded";
import VisibilityOutlinedIcon from "@mui/icons-material/VisibilityOutlined";
import {
    Alert, Box, Button, Chip, Dialog, DialogContent, DialogTitle, Stack, Table, TableBody,
    TableCell, TableContainer, TableHead, TableRow, TextField, Typography,
} from "@mui/material";
import PageContainer from "../../components/layout/PageContainer";
import PageHeader from "../../components/ui/PageHeader";
import PageFilters from "../../components/ui/PageFilters";
import AppTable, { type AcaoTabela, type Coluna } from "../../components/ui/AppTable";
import LoadingState from "../../components/ui/LoadingState";
import { buscarDevolucao, confirmarReembolsoExterno, listarDevolucoes, type FiltrosDevolucao } from "../../services/devolucaoService";
import { mensagemVenda } from "../../services/vendaService";
import { formatarDataHora } from "../../utils/dataHora";
import { obterSessao } from "../../utils/auth/sessao";
import type { ComponenteDevolucao, Devolucao, DevolucaoResumo, MeioReembolso, StatusReembolsoExterno } from "../../types/devolucao";
import type { PaginaResponse } from "../../types/paginacao";
import NovaDevolucaoDialog from "./NovaDevolucaoDialog";

const moeda = (valor: number) => valor.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const ROTULOS_COMPONENTE: Record<ComponenteDevolucao["tipo"], string> = {
    ABATIMENTO_DIVIDA: "Abatimento da dívida da venda",
    REEMBOLSO: "Reembolso ao cliente",
    CREDITO: "Crédito novo ao cliente",
    RESTAURACAO_CREDITO: "Restauração de crédito consumido",
};
const ROTULOS_MEIO: Record<MeioReembolso, string> = { DINHEIRO: "Dinheiro", PIX: "PIX",
    CARTAO_DEBITO: "Cartão de débito", CARTAO_CREDITO: "Cartão de crédito" };
const rotuloStatusExterno = (status: StatusReembolsoExterno | null): { rotulo: string; cor: "warning" | "success" | "error" } =>
    status === "CONFIRMADO" ? { rotulo: "Confirmado", cor: "success" }
        : status === "REJEITADO" ? { rotulo: "Rejeitado", cor: "error" }
        : { rotulo: "Pendente", cor: "warning" };
type Ordenacao = { campo: "id" | "dataHora" | "valorReembolso"; direcao: "asc" | "desc" };

export default function Devolucoes() {
    const [rascunho, setRascunho] = useState({ vendaId: "", dataInicial: "", dataFinal: "" });
    const [filtros, setFiltros] = useState<FiltrosDevolucao>({});
    const [pagina, setPagina] = useState(0);
    const [tamanho, setTamanho] = useState(25);
    const [ordenacao, setOrdenacao] = useState<Ordenacao>({ campo: "dataHora", direcao: "desc" });
    const [resposta, setResposta] = useState<PaginaResponse<DevolucaoResumo>>({ items: [], page: 0, size: 25, totalItems: 0, totalPages: 0 });
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [bloqueadaComercialmente, setBloqueadaComercialmente] = useState(false);
    const [erroFiltros, setErroFiltros] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [novaDevolucao, setNovaDevolucao] = useState(false);
    const [detalheId, setDetalheId] = useState<number | null>(null);
    const [detalhe, setDetalhe] = useState<Devolucao | null>(null);
    const [carregandoDetalhe, setCarregandoDetalhe] = useState(false);
    const [erroDetalhe, setErroDetalhe] = useState("");
    const [tentativaDetalhe, setTentativaDetalhe] = useState(0);
    const perfil = obterSessao()?.perfil;
    const autorizadoConfirmar = perfil === "ADMIN" || perfil === "GERENTE";
    const [evidencia, setEvidencia] = useState("");
    const [confirmandoReembolso, setConfirmandoReembolso] = useState<number | null>(null);
    const [erroConfirmacaoReembolso, setErroConfirmacaoReembolso] = useState("");

    async function confirmarReembolso(reembolsoId: number) {
        if (confirmandoReembolso !== null) return;
        if (!evidencia.trim()) {
            setErroConfirmacaoReembolso("Informe a evidência da operação efetiva (comprovante, end-to-end ou referência).");
            return;
        }
        setConfirmandoReembolso(reembolsoId);
        setErroConfirmacaoReembolso("");
        try {
            const atualizada = await confirmarReembolsoExterno(reembolsoId, evidencia.trim());
            setDetalhe(atualizada);
            setEvidencia("");
        } catch (e) {
            setErroConfirmacaoReembolso(mensagemVenda(e, "Não foi possível confirmar o reembolso. A solicitação continua pendente."));
        } finally {
            setConfirmandoReembolso(null);
        }
    }

    function devolverConfirmada(devolucao: Devolucao) {
        setNovaDevolucao(false);
        setTentativa(v => v + 1);
        setDetalhe(devolucao);
        setDetalheId(devolucao.id);
        setTentativaDetalhe(v => v + 1);
    }

    const carregar = useCallback(async (signal: AbortSignal) => {
        setCarregando(true);
        setErro("");
        setBloqueadaComercialmente(false);
        try {
            const dados = await listarDevolucoes(filtros, pagina, tamanho,
                `${ordenacao.campo},${ordenacao.direcao}`, signal);
            if (signal.aborted) return;
            setResposta(dados);
            if (pagina > 0 && !dados.items.length) setPagina(Math.max(0, dados.totalPages - 1));
        } catch (e) {
            if (!signal.aborted) {
                setBloqueadaComercialmente(axios.isAxiosError(e) && e.response?.status === 423);
                setErro(mensagemVenda(e, "Não foi possível carregar as devoluções."));
            }
        } finally {
            if (!signal.aborted) setCarregando(false);
        }
    }, [filtros, pagina, tamanho, ordenacao]);

    useEffect(() => {
        const controller = new AbortController();
        const timer = setTimeout(() => void carregar(controller.signal), 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [carregar, tentativa]);

    useEffect(() => {
        if (detalheId === null) return;
        const controller = new AbortController();
        const timer = setTimeout(() => {
            setDetalhe(null);
            setErroDetalhe("");
            setEvidencia("");
            setErroConfirmacaoReembolso("");
            setCarregandoDetalhe(true);
            void buscarDevolucao(detalheId, controller.signal).then(setDetalhe).catch(e => {
                if (!controller.signal.aborted) setErroDetalhe(mensagemVenda(e, "Não foi possível carregar o detalhe da devolução."));
            }).finally(() => { if (!controller.signal.aborted) setCarregandoDetalhe(false); });
        }, 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [detalheId, tentativaDetalhe]);

    function aplicarFiltros() {
        const id = rascunho.vendaId.trim();
        if (id && (!/^[1-9]\d*$/.test(id) || !Number.isSafeInteger(Number(id)))) {
            setErroFiltros("Informe um número de venda válido.");
            return;
        }
        if (rascunho.dataInicial && rascunho.dataFinal && rascunho.dataFinal < rascunho.dataInicial) {
            setErroFiltros("A data inicial deve ser anterior ou igual à data final.");
            return;
        }
        setErroFiltros("");
        setPagina(0);
        setFiltros({ vendaId: id ? Number(id) : undefined,
            dataInicial: rascunho.dataInicial || undefined, dataFinal: rascunho.dataFinal || undefined });
    }

    function limparFiltros() {
        setRascunho({ vendaId: "", dataInicial: "", dataFinal: "" });
        setErroFiltros("");
        setFiltros({});
        setPagina(0);
    }

    const colunas: Coluna<DevolucaoResumo>[] = [
        { campo: "id", cabecalho: "Devolução", largura: 120, ordenavel: true,
            render: value => <Typography variant="body2" sx={{ fontWeight: 600 }}>#{String(value ?? "")}</Typography> },
        { campo: "vendaId", cabecalho: "Venda", largura: 110,
            render: value => <Typography variant="body2">#{String(value ?? "")}</Typography> },
        { campo: "dataHora", cabecalho: "Data e hora", largura: 170, ordenavel: true,
            render: value => formatarDataHora(String(value ?? "")) },
        { campo: "operador", cabecalho: "Operador", largura: 180 },
        { campo: "motivo", cabecalho: "Motivo", largura: 260 },
        { campo: "valorReembolso", cabecalho: "Reembolso", largura: 150, alinhar: "right", ordenavel: true,
            render: value => moeda(Number(value ?? 0)) },
    ];
    const acoes: AcaoTabela<DevolucaoResumo>[] = [{ rotulo: "Ver detalhe", icone: <VisibilityOutlinedIcon fontSize="small" />,
        tooltip: "Ver detalhe da devolução", onClick: item => setDetalheId(item.id) }];

    return <PageContainer sx={{ minWidth: 0 }}>
        <PageHeader titulo="Devoluções" descricao="Consulte operações e prepare a seleção de itens da venda original."
            acaoPrincipal={<Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setNovaDevolucao(true)}>
                Nova devolução
            </Button>} />
        <PageFilters>
            <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ width: "100%", alignItems: { sm: "center" } }}>
                <TextField name="vendaId" autoComplete="off" label="Venda" value={rascunho.vendaId} onChange={e => setRascunho(atual => ({ ...atual, vendaId: e.target.value }))}
                    size="small" sx={{ width: { xs: "100%", sm: 145 } }} slotProps={{ htmlInput: { inputMode: "numeric" } }} />
                <TextField name="dataInicial" autoComplete="off" label="Data inicial" type="date" value={rascunho.dataInicial}
                    onChange={e => setRascunho(atual => ({ ...atual, dataInicial: e.target.value }))} size="small"
                    slotProps={{ inputLabel: { shrink: true } }} sx={{ width: { xs: "100%", sm: 170 } }} />
                <TextField name="dataFinal" autoComplete="off" label="Data final" type="date" value={rascunho.dataFinal}
                    onChange={e => setRascunho(atual => ({ ...atual, dataFinal: e.target.value }))} size="small"
                    slotProps={{ inputLabel: { shrink: true } }} sx={{ width: { xs: "100%", sm: 170 } }} />
                <Stack direction="row" spacing={1}>
                    <Button variant="contained" onClick={aplicarFiltros}>Filtrar</Button>
                    <Button variant="outlined" onClick={limparFiltros}>Limpar</Button>
                </Stack>
            </Stack>
        </PageFilters>
        {erroFiltros && <Alert severity="warning" role="alert">{erroFiltros}</Alert>}
        {erro && <Alert severity={bloqueadaComercialmente ? "info" : "error"} role="alert"
            action={bloqueadaComercialmente ? undefined : <Button color="inherit" size="small" onClick={() => setTentativa(v => v + 1)}>Tentar novamente</Button>}>
            {erro}
        </Alert>}
        {!erro && <AppTable colunas={colunas} linhas={resposta.items} carregando={carregando}
            vazio={{ titulo: filtros.vendaId || filtros.dataInicial || filtros.dataFinal ? "Nenhuma devolução encontrada" : "Nenhuma devolução registrada",
                descricao: filtros.vendaId || filtros.dataInicial || filtros.dataFinal ? "Revise os filtros ou tente outro período." : "As devoluções confirmadas aparecerão aqui." ,
                icone: <AssignmentReturnRoundedIcon />,
                acao: !filtros.vendaId && !filtros.dataInicial && !filtros.dataFinal ? <Button onClick={() => setNovaDevolucao(true)}>Preparar devolução</Button> : undefined }}
            acoes={acoes} obterChaveLinha={item => item.id} compacta minWidth={860} ordenacaoRemota
            ordenacao={{ campo: ordenacao.campo, direcao: ordenacao.direcao, onSort: campo => {
                if (campo === "id" || campo === "dataHora" || campo === "valorReembolso") {
                    setOrdenacao(atual => ({ campo, direcao: atual.campo === campo && atual.direcao === "asc" ? "desc" : "asc" }));
                    setPagina(0);
                }
            } }}
            paginacao={{ pagina, linhasPorPagina: tamanho, total: resposta.totalItems,
                opcoesLinhasPorPagina: [10, 25, 50, 100], onPageChange: setPagina,
                onRowsPerPageChange: valor => { setTamanho(valor); setPagina(0); } }} />}

        {novaDevolucao && <NovaDevolucaoDialog open onClose={() => setNovaDevolucao(false)} onConfirmed={devolverConfirmada} />}
        <Dialog open={detalheId !== null} onClose={() => setDetalheId(null)} fullWidth maxWidth="md"
            aria-labelledby="detalhe-devolucao-titulo" aria-describedby="detalhe-devolucao-descricao">
            <DialogTitle id="detalhe-devolucao-titulo">Detalhe da devolução{detalhe ? ` #${detalhe.id}` : ""}</DialogTitle>
            <DialogContent dividers sx={{ overscrollBehavior: "contain" }}>
                <Typography id="detalhe-devolucao-descricao" variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                    Comprovante operacional — não fiscal.
                </Typography>
                {carregandoDetalhe ? <LoadingState tamanho="pequeno" mensagem="Carregando detalhe…" />
                        : erroDetalhe ? <Alert severity="error" role="alert" action={
                            <Button color="inherit" size="small" onClick={() => setTentativaDetalhe(v => v + 1)}>Tentar novamente</Button>
                        }>{erroDetalhe}</Alert>
                        : detalhe && <Stack spacing={2}>
                            <Box sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", sm: "repeat(2, minmax(0, 1fr))" }, gap: 1.5 }}>
                                <Typography variant="body2"><strong>Venda:</strong> #{detalhe.vendaId}</Typography>
                                <Typography variant="body2"><strong>Data:</strong> {formatarDataHora(detalhe.dataHora)}</Typography>
                                <Typography variant="body2"><strong>Operador:</strong> {detalhe.operador}</Typography>
                                <Typography variant="body2"><strong>Valor reconhecido:</strong> {moeda(
                                    detalhe.valorAbatimento + detalhe.valorRestauracao + detalhe.valorCredito + detalhe.valorReembolso)}</Typography>
                                <Typography variant="body2"><strong>Abatimento da dívida:</strong> {moeda(detalhe.valorAbatimento)}</Typography>
                                <Typography variant="body2"><strong>Restauração de crédito:</strong> {moeda(detalhe.valorRestauracao)}</Typography>
                                <Typography variant="body2"><strong>Reembolso:</strong> {moeda(detalhe.valorReembolso)}</Typography>
                                <Typography variant="body2"><strong>Crédito novo ao cliente:</strong> {moeda(detalhe.valorCredito)}</Typography>
                                <Typography variant="body2"><strong>Sessão de caixa:</strong> #{detalhe.sessaoCaixaId}</Typography>
                                <Typography variant="body2"><strong>Movimento de caixa:</strong> {detalhe.movimentacaoCaixaId ? `#${detalhe.movimentacaoCaixaId}` : "—"}</Typography>
                                <Typography variant="body2" sx={{ gridColumn: { sm: "1 / -1" } }}><strong>Motivo:</strong> {detalhe.motivo}</Typography>
                            </Box>
                            <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                                <Table size="small" aria-label="Itens devolvidos" sx={{ minWidth: 560 }}>
                                    <TableHead><TableRow><TableCell>Produto</TableCell><TableCell align="right">Quantidade</TableCell>
                                        <TableCell>Condição</TableCell><TableCell align="right">Valor elegível</TableCell></TableRow></TableHead>
                                    <TableBody>{detalhe.itens.map(item => <TableRow key={item.itemVendaId}>
                                        <TableCell>{item.nomeProduto}</TableCell><TableCell align="right">{item.quantidade.toLocaleString("pt-BR", { maximumFractionDigits: 3 })}</TableCell>
                                        <TableCell>{item.condicao === "AVARIADO" ? "Avariado" : "Próprio para revenda"}</TableCell>
                                        <TableCell align="right">{moeda(item.valorElegivel)}</TableCell>
                                    </TableRow>)}</TableBody>
                                </Table>
                            </TableContainer>
                            {!!detalhe.componentes?.length && <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                                <Table size="small" aria-label="Componentes financeiros da devolução" sx={{ minWidth: 560 }}>
                                    <TableHead><TableRow><TableCell>Componente financeiro</TableCell>
                                        <TableCell align="right">Valor</TableCell><TableCell>Situação</TableCell></TableRow></TableHead>
                                    <TableBody>{detalhe.componentes.map((componente, indice) => {
                                        const externo = componente.tipo === "REEMBOLSO" && componente.reembolsoExternoId !== null
                                            ? rotuloStatusExterno(componente.statusReembolsoExterno) : null;
                                        return <TableRow key={indice}>
                                            <TableCell>{ROTULOS_COMPONENTE[componente.tipo]}
                                                {componente.meioReembolso && <Typography variant="caption" color="text.secondary" component="div">
                                                    Meio: {ROTULOS_MEIO[componente.meioReembolso]}
                                                </Typography>}
                                            </TableCell>
                                            <TableCell align="right">{moeda(componente.valor)}</TableCell>
                                            <TableCell>{externo
                                                ? <Chip size="small" color={externo.cor} label={externo.rotulo} />
                                                : <Chip size="small" variant="outlined" label="Aplicado" />}</TableCell>
                                        </TableRow>;
                                    })}</TableBody>
                                </Table>
                            </TableContainer>}
                            {detalhe.componentes?.some(c => c.tipo === "REEMBOLSO" && c.reembolsoExternoId !== null
                                && c.statusReembolsoExterno === "PENDENTE") && (autorizadoConfirmar
                                ? <Stack spacing={1} sx={{ p: 1.5, border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                                    <Typography variant="body2">
                                        <strong>Confirmação de reembolso externo:</strong> a solicitação <strong>não é uma liquidação</strong>.
                                        Confirme apenas após a restituição efetiva ao cliente, com evidência.
                                    </Typography>
                                    <Stack direction={{ xs: "column", sm: "row" }} spacing={1}>
                                        <TextField size="small" fullWidth label="Evidência da operação (obrigatória)" value={evidencia}
                                            onChange={e => setEvidencia(e.target.value)} disabled={confirmandoReembolso !== null}
                                            slotProps={{ htmlInput: { maxLength: 500 } }} />
                                        <Button variant="contained" disabled={confirmandoReembolso !== null}
                                            startIcon={<TaskAltRoundedIcon />}
                                            onClick={() => {
                                                const pendente = detalhe.componentes.find(c => c.tipo === "REEMBOLSO"
                                                    && c.reembolsoExternoId !== null && c.statusReembolsoExterno === "PENDENTE");
                                                if (pendente?.reembolsoExternoId != null) void confirmarReembolso(pendente.reembolsoExternoId);
                                            }}>
                                            {confirmandoReembolso !== null ? "Confirmando…" : "Confirmar reembolso efetivo"}
                                        </Button>
                                    </Stack>
                                    {erroConfirmacaoReembolso && <Alert severity="error" role="alert">{erroConfirmacaoReembolso}</Alert>}
                                </Stack>
                                : <Alert severity="info">Reembolso externo pendente de confirmação efetiva. Somente ADMIN ou GERENTE podem confirmar.</Alert>)}
                        </Stack>}
            </DialogContent>
        </Dialog>
    </PageContainer>;
}
