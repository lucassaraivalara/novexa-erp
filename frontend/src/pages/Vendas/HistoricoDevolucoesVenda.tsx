import { useEffect, useState } from "react";
import axios from "axios";
import AssignmentReturnRoundedIcon from "@mui/icons-material/AssignmentReturnRounded";
import VisibilityOutlinedIcon from "@mui/icons-material/VisibilityOutlined";
import {
    Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle,
    IconButton, Stack, Table, TableBody, TableCell, TableContainer, TableHead,
    TablePagination, TableRow, Tooltip, Typography,
} from "@mui/material";
import EmptyState from "../../components/ui/EmptyState";
import LoadingState from "../../components/ui/LoadingState";
import { buscarDevolucao, listarDevolucoes } from "../../services/devolucaoService";
import { mensagemVenda } from "../../services/vendaService";
import { formatarDataHora } from "../../utils/dataHora";
import type { ComponenteDevolucao, Devolucao, DevolucaoResumo, MeioReembolso } from "../../types/devolucao";
import type { PaginaResponse } from "../../types/paginacao";

const moeda = (valor: number) => valor.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const quantidade = (valor: number) => valor.toLocaleString("pt-BR", { maximumFractionDigits: 3 });
const ROTULOS_COMPONENTE: Record<ComponenteDevolucao["tipo"], string> = {
    ABATIMENTO_DIVIDA: "Abatimento da dívida da venda",
    REEMBOLSO: "Reembolso ao cliente",
    CREDITO: "Crédito novo ao cliente",
    RESTAURACAO_CREDITO: "Restauração de crédito consumido",
};
const ROTULOS_MEIO: Record<MeioReembolso, string> = { DINHEIRO: "Dinheiro", PIX: "PIX",
    CARTAO_DEBITO: "Cartão de débito", CARTAO_CREDITO: "Cartão de crédito" };

export default function HistoricoDevolucoesVenda({ vendaId }: { vendaId: number }) {
    const [pagina, setPagina] = useState(0);
    const [tamanho, setTamanho] = useState(10);
    const [resposta, setResposta] = useState<PaginaResponse<DevolucaoResumo>>({
        items: [], page: 0, size: 10, totalItems: 0, totalPages: 0,
    });
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [bloqueadaComercialmente, setBloqueadaComercialmente] = useState(false);
    const [tentativa, setTentativa] = useState(0);
    const [devolucaoId, setDevolucaoId] = useState<number | null>(null);
    const [devolucao, setDevolucao] = useState<Devolucao | null>(null);
    const [carregandoDetalhe, setCarregandoDetalhe] = useState(false);
    const [erroDetalhe, setErroDetalhe] = useState("");
    const [tentativaDetalhe, setTentativaDetalhe] = useState(0);

    useEffect(() => {
        const controller = new AbortController();
        const timer = setTimeout(() => {
            void listarDevolucoes({ vendaId }, pagina, tamanho, "dataHora,desc", controller.signal)
                .then(dados => { if (!controller.signal.aborted) { setResposta(dados); setErro(""); setBloqueadaComercialmente(false); } })
                .catch(e => {
                    if (!controller.signal.aborted) {
                        setBloqueadaComercialmente(axios.isAxiosError(e) && e.response?.status === 423);
                        setErro(mensagemVenda(e, "Não foi possível carregar as devoluções desta venda."));
                    }
                })
                .finally(() => { if (!controller.signal.aborted) setCarregando(false); });
        }, 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [vendaId, pagina, tamanho, tentativa]);

    useEffect(() => {
        if (devolucaoId === null) return;
        const controller = new AbortController();
        void buscarDevolucao(devolucaoId, controller.signal).then(dados => {
            if (!controller.signal.aborted) setDevolucao(dados);
        }).catch(e => {
            if (!controller.signal.aborted) setErroDetalhe(mensagemVenda(e, "Não foi possível abrir o comprovante da devolução."));
        }).finally(() => { if (!controller.signal.aborted) setCarregandoDetalhe(false); });
        return () => controller.abort();
    }, [devolucaoId, tentativaDetalhe]);

    function abrirDetalhe(id: number) {
        setDevolucao(null);
        setErroDetalhe("");
        setCarregandoDetalhe(true);
        setDevolucaoId(id);
        setTentativaDetalhe(atual => atual + 1);
    }

    return <>
        <Stack component="section" aria-labelledby={`historico-devolucoes-${vendaId}`} spacing={1.25} sx={{ minWidth: 0 }}>
            <Stack direction="row" spacing={1} sx={{ alignItems: "center" }}>
                <AssignmentReturnRoundedIcon color="action" fontSize="small" aria-hidden="true" />
                <Typography id={`historico-devolucoes-${vendaId}`} component="h3" variant="h6" sx={{ fontSize: 16, fontWeight: 700 }}>
                    Devoluções vinculadas
                </Typography>
            </Stack>
            <Typography variant="body2" color="text.secondary">
                A venda e o faturamento original permanecem inalterados. Cada operação pode abater dívida, restaurar crédito consumido, reembolsar e gerar crédito novo.
            </Typography>
            {carregando ? <LoadingState tamanho="pequeno" mensagem="Consultando devoluções da venda…" />
                : erro ? <Alert severity={bloqueadaComercialmente ? "info" : "error"} role="alert"
                    action={bloqueadaComercialmente ? undefined : <Button color="inherit" size="small" onClick={() => {
                        setCarregando(true); setErro(""); setTentativa(atual => atual + 1);
                    }}>Tentar novamente</Button>}>{erro}</Alert>
                    : resposta.items.length === 0 ? <EmptyState titulo="Nenhuma devolução registrada"
                        descricao="Quando houver uma devolução confirmada, ela aparecerá vinculada a esta venda." icone={<AssignmentReturnRoundedIcon />} sx={{ py: 2 }} />
                        : <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                            <Table size="small" aria-label={`Histórico de devoluções da venda ${vendaId}`} sx={{ minWidth: 700 }}>
                                <TableHead><TableRow>
                                    <TableCell>Operação</TableCell><TableCell>Data</TableCell><TableCell>Motivo</TableCell>
                                    <TableCell align="right">Reembolso</TableCell><TableCell>Situação</TableCell><TableCell align="right">Detalhes</TableCell>
                                </TableRow></TableHead>
                                <TableBody>{resposta.items.map(item => <TableRow key={item.id} hover>
                                    <TableCell><Typography variant="body2" sx={{ fontWeight: 600 }}>Devolução #{item.id}</Typography></TableCell>
                                    <TableCell>{formatarDataHora(item.dataHora)}</TableCell>
                                    <TableCell sx={{ maxWidth: 260, overflowWrap: "anywhere" }}>{item.motivo}</TableCell>
                                    <TableCell align="right" sx={{ whiteSpace: "nowrap", fontVariantNumeric: "tabular-nums" }}>{moeda(item.valorReembolso)}</TableCell>
                                    <TableCell><Chip size="small" color="success" label="Confirmada" /></TableCell>
                                    <TableCell align="right">
                                        <Tooltip title={`Abrir comprovante da devolução ${item.id}`}>
                                            <IconButton aria-label={`Abrir comprovante da devolução ${item.id}`} size="small" onClick={() => abrirDetalhe(item.id)}>
                                                <VisibilityOutlinedIcon fontSize="small" />
                                            </IconButton>
                                        </Tooltip>
                                    </TableCell>
                                </TableRow>)}</TableBody>
                            </Table>
                            <TablePagination component="div" count={resposta.totalItems} page={pagina} rowsPerPage={tamanho}
                                rowsPerPageOptions={[5, 10, 25]} labelRowsPerPage="Devoluções por página"
                                onPageChange={(_, value) => { setCarregando(true); setPagina(value); }}
                                onRowsPerPageChange={event => { setCarregando(true); setTamanho(Number(event.target.value)); setPagina(0); }} />
                        </TableContainer>}
        </Stack>
        <Dialog open={devolucaoId !== null} onClose={() => setDevolucaoId(null)} fullWidth maxWidth="md"
            aria-labelledby={`comprovante-devolucao-${devolucaoId}`}>
            <DialogTitle id={`comprovante-devolucao-${devolucaoId}`}>
                Comprovante operacional não fiscal{devolucao ? ` · devolução #${devolucao.id}` : ""}
            </DialogTitle>
            <DialogContent dividers>
                <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                    Este comprovante não é documento fiscal. A venda original permanece FATURADA, com os valores históricos preservados.
                </Typography>
                {carregandoDetalhe ? <LoadingState tamanho="pequeno" mensagem="Carregando comprovante…" />
                    : erroDetalhe ? <Alert severity="error" role="alert" action={<Button color="inherit" size="small" onClick={() => abrirDetalhe(devolucaoId!)}>Tentar novamente</Button>}>{erroDetalhe}</Alert>
                        : devolucao && <Stack spacing={2}>
                            <Box component="dl" sx={{ m: 0, display: "grid", gridTemplateColumns: { xs: "1fr", sm: "repeat(2, minmax(0, 1fr))" }, gap: 1.5 }}>
                                <Typography component="div" variant="body2"><strong>Venda original:</strong> #{devolucao.vendaId}</Typography>
                                <Typography component="div" variant="body2"><strong>Operação:</strong> Devolução #{devolucao.id}</Typography>
                                <Typography component="div" variant="body2"><strong>Data:</strong> {formatarDataHora(devolucao.dataHora)}</Typography>
                                <Typography component="div" variant="body2"><strong>Situação:</strong> Confirmada (não fiscal)</Typography>
                                <Typography component="div" variant="body2"><strong>Operador:</strong> {devolucao.operador}</Typography>
                                <Typography component="div" variant="body2"><strong>Valor reconhecido:</strong> {moeda(
                                    devolucao.valorAbatimento + devolucao.valorRestauracao + devolucao.valorCredito + devolucao.valorReembolso)}</Typography>
                                <Typography component="div" variant="body2"><strong>Abatimento da dívida:</strong> {moeda(devolucao.valorAbatimento)}</Typography>
                                <Typography component="div" variant="body2"><strong>Restauração de crédito:</strong> {moeda(devolucao.valorRestauracao)}</Typography>
                                <Typography component="div" variant="body2"><strong>Reembolso:</strong> {moeda(devolucao.valorReembolso)}</Typography>
                                <Typography component="div" variant="body2"><strong>Crédito novo ao cliente:</strong> {moeda(devolucao.valorCredito)}</Typography>
                                <Typography component="div" variant="body2" sx={{ gridColumn: { sm: "1 / -1" } }}><strong>Motivo:</strong> {devolucao.motivo}</Typography>
                            </Box>
                            {!!devolucao.componentes?.length && <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
                                {devolucao.componentes.map((componente, indice) => <Typography component="li" key={indice} variant="body2">
                                    {ROTULOS_COMPONENTE[componente.tipo]} · {moeda(componente.valor)}
                                    {componente.meioReembolso ? ` · meio: ${ROTULOS_MEIO[componente.meioReembolso]}` : ""}
                                    {componente.reembolsoExternoId !== null ? componente.statusReembolsoExterno === "CONFIRMADO"
                                        ? " · reembolso externo confirmado"
                                        : componente.statusReembolsoExterno === "REJEITADO"
                                            ? " · reembolso externo rejeitado"
                                            : " · reembolso externo pendente (solicitação, não liquidação)"
                                        : ""}
                                </Typography>)}
                            </Box>}
                            <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5 }}>
                                <Table size="small" aria-label={`Itens da devolução ${devolucao.id}`} sx={{ minWidth: 560 }}>
                                    <TableHead><TableRow><TableCell>Produto</TableCell><TableCell align="right">Quantidade</TableCell>
                                        <TableCell>Condição</TableCell><TableCell align="right">Valor devolvido</TableCell></TableRow></TableHead>
                                    <TableBody>{devolucao.itens.map(item => <TableRow key={item.itemVendaId}>
                                        <TableCell>{item.nomeProduto}</TableCell><TableCell align="right">{quantidade(item.quantidade)}</TableCell>
                                        <TableCell>{item.condicao === "AVARIADO" ? "Avariado" : "Próprio para revenda"}</TableCell>
                                        <TableCell align="right">{moeda(item.valorElegivel)}</TableCell>
                                    </TableRow>)}</TableBody>
                                </Table>
                            </TableContainer>
                            <Typography variant="caption" color="text.secondary">
                                Sessão de Caixa #{devolucao.sessaoCaixaId} · movimento de reembolso #{devolucao.movimentacaoCaixaId ?? "—"}
                            </Typography>
                        </Stack>}
            </DialogContent>
            <DialogActions><Button onClick={() => setDevolucaoId(null)}>Fechar</Button></DialogActions>
        </Dialog>
    </>;
}
