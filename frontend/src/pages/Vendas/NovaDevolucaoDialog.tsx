import { useEffect, useMemo, useRef, useState } from "react";
import axios from "axios";
import SearchRoundedIcon from "@mui/icons-material/SearchRounded";
import {
    Alert, Box, Button, Checkbox, Dialog, DialogActions, DialogContent, DialogTitle,
    FormControlLabel, MenuItem, Stack, Table, TableBody, TableCell, TableContainer,
    TableHead, TableRow, TextField, Typography,
} from "@mui/material";
import { CampoQuantidade } from "../../components/ui/CampoDecimal";
import LoadingState from "../../components/ui/LoadingState";
import { listarSessoesAbertas, mensagemCaixa } from "../../services/caixaService";
import { buscarElegibilidadeDevolucao, confirmarDevolucao } from "../../services/devolucaoService";
import { mensagemVenda } from "../../services/vendaService";
import { numeroDecimal } from "../../utils/numeroFormulario";
import { obterSessao } from "../../utils/auth/sessao";
import type { SessaoCaixaAberta } from "../../types/caixa";
import type { CondicaoDevolucao, ConfirmarDevolucao, Devolucao, ElegibilidadeDevolucao,
    ItemElegibilidadeDevolucao, MeioReembolso } from "../../types/devolucao";

type Props = { open: boolean; onClose: () => void; onConfirmed: (devolucao: Devolucao) => void; vendaIdInicial?: number | null };
type TentativaPendente = {
    chave: string;
    pedido: ConfirmarDevolucao;
    valorReconhecidoPrevisto: number;
    itensResumo: { itemVendaId: number; produto: string; quantidade: number; valor: number; condicao: CondicaoDevolucao }[];
};
const moeda = (valor: number) => valor.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const quantidade = (valor: number) => valor.toLocaleString("pt-BR", { minimumFractionDigits: 0, maximumFractionDigits: 3 });
const arredondarCentavos = (centavos: bigint, unidades: bigint, original: bigint) =>
    (2n * centavos * unidades + original) / (2n * original);

const ROTULOS_MEIO: Record<MeioReembolso, string> = {
    DINHEIRO: "Dinheiro (sessão atual)",
    PIX: "PIX (reembolso externo)",
    CARTAO_DEBITO: "Cartão de débito (reembolso externo)",
    CARTAO_CREDITO: "Cartão de crédito (reembolso externo)",
};

function estimarValor(item: ItemElegibilidadeDevolucao, solicitada: number): number {
    const original = BigInt(Math.round(item.quantidadeOriginal * 1000));
    const anterior = BigInt(Math.round(item.quantidadeDevolvida * 1000));
    const nova = BigInt(Math.round(solicitada * 1000));
    const totalCentavos = BigInt(Math.round(item.valorElegivelOriginal * 100));
    const antes = arredondarCentavos(totalCentavos, anterior, original);
    const depois = arredondarCentavos(totalCentavos, anterior + nova, original);
    return Number(depois - antes) / 100;
}

function quantidadeCanonica(valor: number): string {
    return valor.toFixed(3).replace(/\.?0+$/, "");
}

export default function NovaDevolucaoDialog({ open, onClose, onConfirmed, vendaIdInicial = null }: Props) {
    const sessaoUsuario = obterSessao();
    const usuarioId = sessaoUsuario?.id;
    const armazenamentoPendente = `novexa-devolucao-pendente:${sessaoUsuario?.empresa?.id ?? ""}:${usuarioId ?? ""}`;
    const autorizado = (sessaoUsuario?.perfil === "ADMIN" || sessaoUsuario?.perfil === "GERENTE") && usuarioId !== undefined;
    const [pendente, setPendente] = useState<TentativaPendente | null>(() => {
        try {
            const salvo = sessionStorage.getItem(armazenamentoPendente);
            if (!salvo) return null;
            const parsed = JSON.parse(salvo) as TentativaPendente & { reembolsoPrevisto?: number };
            return { ...parsed, valorReconhecidoPrevisto: parsed.valorReconhecidoPrevisto ?? parsed.reembolsoPrevisto ?? 0 };
        } catch { return null; }
    });
    const [vendaTexto, setVendaTexto] = useState(() => pendente ? String(pendente.pedido.vendaId) : vendaIdInicial ? String(vendaIdInicial) : "");
    const [consulta, setConsulta] = useState<ElegibilidadeDevolucao | null>(null);
    const [quantidades, setQuantidades] = useState<Record<number, string>>(() => Object.fromEntries(
        (pendente?.pedido.itens ?? []).map(item => [item.itemVendaId, item.quantidade])));
    const [condicoes, setCondicoes] = useState<Record<number, CondicaoDevolucao | "">>(() => Object.fromEntries(
        (pendente?.pedido.itens ?? []).map(item => [item.itemVendaId, item.condicao])));
    const [motivo, setMotivo] = useState(() => pendente?.pedido.motivo ?? "");
    const [valorReembolsoTexto, setValorReembolsoTexto] = useState(() =>
        pendente?.pedido.valorReembolso ? String(pendente.pedido.valorReembolso) : "");
    const [meioReembolso, setMeioReembolso] = useState<MeioReembolso | "">(() => pendente?.pedido.meioReembolso ?? "");
    const [valorCreditoTexto, setValorCreditoTexto] = useState(() =>
        pendente?.pedido.valorCredito ? String(pendente.pedido.valorCredito) : "");
    const destinosEditados = useRef(!!pendente);
    const [sessoes, setSessoes] = useState<SessaoCaixaAberta[]>([]);
    const [sessaoId, setSessaoId] = useState(() => pendente ? String(pendente.pedido.sessaoCaixaId) : "");
    const [carregandoSessoes, setCarregandoSessoes] = useState(autorizado && !pendente);
    const [erroSessoes, setErroSessoes] = useState("");
    const [tentativaSessoes, setTentativaSessoes] = useState(0);
    const [carregando, setCarregando] = useState(!!pendente || (open && vendaIdInicial !== null && !pendente));
    const [erro, setErro] = useState("");
    const [erroConfirmacao, setErroConfirmacao] = useState("");
    const [retryConfirmacao, setRetryConfirmacao] = useState(false);
    const [bloqueadaComercialmente, setBloqueadaComercialmente] = useState(false);
    const [erroRetentavel, setErroRetentavel] = useState(false);
    const [confirmacaoAberta, setConfirmacaoAberta] = useState(false);
    const [salvando, setSalvando] = useState(false);
    const controller = useRef<AbortController | null>(null);

    useEffect(() => () => controller.current?.abort(), []);

    useEffect(() => {
        if (!open || !autorizado || usuarioId === undefined || pendente) return;
        const atual = new AbortController();
        void listarSessoesAbertas(atual.signal).then(resultado => {
            if (atual.signal.aborted) return;
            const doOperador = resultado.filter(item => item.operadorAbertura.id === usuarioId);
            setSessoes(doOperador);
            setSessaoId(previous => doOperador.some(item => String(item.sessaoId) === previous)
                ? previous : doOperador.length === 1 ? String(doOperador[0].sessaoId) : "");
        }).catch(e => {
            if (!atual.signal.aborted) setErroSessoes(mensagemCaixa(e, "Não foi possível consultar sua sessão de Caixa."));
        }).finally(() => { if (!atual.signal.aborted) setCarregandoSessoes(false); });
        return () => atual.abort();
    }, [open, autorizado, usuarioId, tentativaSessoes, pendente]);

    async function consultarVenda(vendaId: number, sinal: AbortSignal) {
        setCarregando(true);
        setErro("");
        setBloqueadaComercialmente(false);
        setErroRetentavel(false);
        setConsulta(null);
        setQuantidades({});
        setCondicoes({});
        setMotivo("");
        setValorReembolsoTexto("");
        setMeioReembolso("");
        setValorCreditoTexto("");
        destinosEditados.current = false;
        setErroConfirmacao("");
        try {
            const resposta = await buscarElegibilidadeDevolucao(vendaId, sinal);
            if (!sinal.aborted) setConsulta(resposta);
        } catch (e) {
            if (!sinal.aborted) {
                const bloqueada = axios.isAxiosError(e) && e.response?.status === 423;
                setBloqueadaComercialmente(bloqueada);
                setErroRetentavel(!bloqueada);
                setErro(mensagemVenda(e, "Não foi possível consultar a venda. Tente novamente."));
            }
        } finally {
            if (!sinal.aborted) setCarregando(false);
        }
    }

    useEffect(() => {
        if (!open || pendente || vendaIdInicial === null) return;
        const atual = new AbortController();
        const id = vendaIdInicial;
        const agendado = window.setTimeout(() => { if (!atual.signal.aborted) void consultarVenda(id, atual.signal); }, 0);
        return () => { atual.abort(); window.clearTimeout(agendado); };
    }, [open, vendaIdInicial, pendente]);

    useEffect(() => {
        if (!open || !pendente || consulta?.vendaId === pendente.pedido.vendaId) return;
        const atual = new AbortController();
        void buscarElegibilidadeDevolucao(pendente.pedido.vendaId, atual.signal).then(resposta => {
            if (!atual.signal.aborted) setConsulta(resposta);
        }).catch(e => {
            if (!atual.signal.aborted) {
                const bloqueada = axios.isAxiosError(e) && e.response?.status === 423;
                setBloqueadaComercialmente(bloqueada);
                setErro(mensagemVenda(e, "Não foi possível recuperar a venda da tentativa pendente."));
            }
        }).finally(() => { if (!atual.signal.aborted) setCarregando(false); });
        return () => atual.abort();
    }, [open, pendente, consulta?.vendaId]);

    async function pesquisarVenda() {
        if (pendente) return;
        const vendaId = Number(vendaTexto.trim());
        if (!/^[1-9]\d*$/.test(vendaTexto.trim()) || !Number.isSafeInteger(vendaId)) {
            setErro("Informe o número válido da venda original.");
            setBloqueadaComercialmente(false);
            setErroRetentavel(false);
            setConsulta(null);
            return;
        }
        controller.current?.abort();
        const atual = new AbortController();
        controller.current = atual;
        await consultarVenda(vendaId, atual.signal);
    }

    function alterarSelecao(itemId: number, selecionado: boolean, saldo: number) {
        setQuantidades(atuais => {
            const proximas = { ...atuais };
            if (selecionado) proximas[itemId] = String(saldo);
            else delete proximas[itemId];
            return proximas;
        });
        if (!selecionado) setCondicoes(atuais => ({ ...atuais, [itemId]: "" }));
    }

    function alterarQuantidade(itemId: number, valor: string, limite: number) {
        if (!valor.trim()) {
            setQuantidades(atuais => ({ ...atuais, [itemId]: "" }));
            return true;
        }
        const numero = numeroDecimal(valor, 3);
        if (numero === null || numero <= 0 || numero > limite) return false;
        setQuantidades(atuais => ({ ...atuais, [itemId]: valor }));
        return true;
    }

    const itensSelecionados = useMemo(() =>
        consulta?.itens.filter(item => quantidades[item.itemVendaId] !== undefined) ?? [], [consulta, quantidades]);
    const itensValidos = !!pendente || itensSelecionados.every(item => {
        const valor = numeroDecimal(quantidades[item.itemVendaId], 3);
        return valor !== null && valor > 0 && valor <= item.quantidadeRestante && !!condicoes[item.itemVendaId];
    });
    const reconhecido = useMemo(() => itensSelecionados.reduce((total, item) => {
        const q = numeroDecimal(quantidades[item.itemVendaId], 3);
        return total + (q !== null && q > 0 ? estimarValor(item, q) : 0);
    }, 0), [itensSelecionados, quantidades]);
    const abatimento = useMemo(() => consulta ? Math.min(reconhecido, consulta.valorDividaPendente) : 0, [consulta, reconhecido]);
    const restauracao = useMemo(() => consulta ? Math.min(reconhecido - abatimento, consulta.valorCreditoConsumido) : 0, [consulta, reconhecido, abatimento]);
    const excedente = Math.max(0, reconhecido - abatimento - restauracao);
    const reembolsoNum = numeroDecimal(valorReembolsoTexto, 2) ?? 0;
    const creditoNum = numeroDecimal(valorCreditoTexto, 2) ?? 0;
    const destinosFecham = Math.abs(reembolsoNum + creditoNum - excedente) < 0.005;
    const destinosValidos = !!pendente || (destinosFecham
        && (reembolsoNum <= 0 || meioReembolso !== "")
        && (creditoNum <= 0 || consulta?.clienteId != null));

    // Padrão do fluxo principal: excedente integral como reembolso em dinheiro até o operador decidir dividir.
    useEffect(() => {
        if (pendente || destinosEditados.current || !consulta) return;
        setValorReembolsoTexto(excedente > 0 ? excedente.toFixed(2) : "");
        setMeioReembolso(excedente > 0 ? "DINHEIRO" : "");
        setValorCreditoTexto("");
    }, [pendente, consulta, excedente]);

    function tocarDestinos() { destinosEditados.current = true; }

    function criarPedido(): ConfirmarDevolucao | null {
        if (pendente) return pendente.pedido;
        if (!consulta || !sessaoId || !motivo.trim() || motivo.trim().length > 500 || !itensSelecionados.length || !itensValidos || !destinosValidos) return null;
        return {
            vendaId: consulta.vendaId,
            sessaoCaixaId: Number(sessaoId),
            motivo: motivo.trim(),
            itens: itensSelecionados.map(item => ({
                itemVendaId: item.itemVendaId,
                quantidade: quantidadeCanonica(numeroDecimal(quantidades[item.itemVendaId], 3)!),
                condicao: condicoes[item.itemVendaId] as CondicaoDevolucao,
            })),
            valorReembolso: reembolsoNum,
            meioReembolso: reembolsoNum > 0 ? meioReembolso as MeioReembolso : null,
            valorCredito: creditoNum,
        };
    }

    async function confirmar() {
        if (salvando) return;
        const pedido = criarPedido();
        if (!pedido) {
            setErroConfirmacao("Confira o motivo, a sessão de Caixa, os itens e a distribuição do excedente entre reembolso e crédito.");
            return;
        }
        const operacao: TentativaPendente = pendente ?? {
            chave: crypto.randomUUID(),
            pedido,
            valorReconhecidoPrevisto: reconhecido,
            itensResumo: itensSelecionados.map(item => ({
                itemVendaId: item.itemVendaId,
                produto: item.produto,
                quantidade: numeroDecimal(quantidades[item.itemVendaId], 3)!,
                valor: estimarValor(item, numeroDecimal(quantidades[item.itemVendaId], 3)!),
                condicao: condicoes[item.itemVendaId] as CondicaoDevolucao,
            })),
        };
        try { sessionStorage.setItem(armazenamentoPendente, JSON.stringify(operacao)); }
        catch {
            setErroConfirmacao("Não foi possível guardar a chave e o pedido desta tentativa com segurança. Nenhum envio foi feito; libere o armazenamento da sessão e tente novamente.");
            return;
        }
        setPendente(operacao);
        setSalvando(true);
        setErroConfirmacao("");
        setRetryConfirmacao(false);
        try {
            const resultado = await confirmarDevolucao(operacao.pedido, operacao.chave);
            try { sessionStorage.removeItem(armazenamentoPendente); } catch { /* Confirmação já concluída pelo servidor. */ }
            setPendente(null);
            setConfirmacaoAberta(false);
            onConfirmed(resultado);
        } catch (e) {
            const bloqueada = axios.isAxiosError(e) && e.response?.status === 423;
            const incerta = !axios.isAxiosError(e) || !e.response || e.response.status >= 500;
            if (!incerta) {
                try { sessionStorage.removeItem(armazenamentoPendente); } catch { /* Erro HTTP conhecido; formulário segue editável. */ }
                setPendente(null);
            }
            setRetryConfirmacao(incerta);
            setBloqueadaComercialmente(bloqueada);
            setErroConfirmacao(mensagemVenda(e, incerta
                ? "Não foi possível confirmar a resposta do servidor. Repita a mesma solicitação para consultar o resultado sem duplicar a operação."
                : "A devolução não foi confirmada. Corrija os dados indicados e revise a operação novamente."));
        } finally {
            setSalvando(false);
        }
    }

    const pedido = criarPedido();
    const sessaoSelecionada = sessoes.find(item => String(item.sessaoId) === sessaoId);
    const possuiCliente = consulta?.clienteId != null;

    return <>
        <Dialog open={open} onClose={salvando ? undefined : onClose} fullWidth maxWidth="lg" aria-labelledby="nova-devolucao-titulo"
            aria-describedby="nova-devolucao-descricao">
            <DialogTitle id="nova-devolucao-titulo">Preparar devolução</DialogTitle>
            <DialogContent dividers sx={{ overscrollBehavior: "contain" }}>
                <Stack spacing={2}>
                    <Typography id="nova-devolucao-descricao" variant="body2" color="text.secondary">
                        Localize a venda faturada, selecione os itens, informe o motivo e a condição dos produtos e revise os destinos financeiros antes de confirmar.
                    </Typography>
                    {!autorizado && <Alert severity="warning">A confirmação de devoluções é restrita a ADMIN e GERENTE. Consulte a venda sem efetivar a operação.</Alert>}
                    <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { xs: "stretch", sm: "flex-start" } }}>
                        <TextField name="vendaId" autoComplete="off" label="Número da venda" value={vendaTexto} disabled={!!pendente || vendaIdInicial !== null} onChange={e => setVendaTexto(e.target.value)}
                            onKeyDown={e => { if (e.key === "Enter") void pesquisarVenda(); }} size="small"
                            sx={{ width: { xs: "100%", sm: 220 } }} slotProps={{ htmlInput: { inputMode: "numeric", "aria-label": "Número da venda original" } }} />
                        <Button variant="contained" startIcon={<SearchRoundedIcon />} onClick={() => void pesquisarVenda()}
                            disabled={carregando || !!pendente || vendaIdInicial !== null} sx={{ minHeight: 40 }}>Consultar venda</Button>
                    </Stack>
                    {pendente && <Alert severity="warning" role="status">Há uma confirmação com resposta incerta. Revise a tentativa salva e reenvie o mesmo pedido para obter o resultado; os dados estão bloqueados para evitar uma devolução diferente em duplicidade.</Alert>}
                    {erro && <Alert severity={bloqueadaComercialmente ? "info" : "error"} role="alert"
                        action={!erroRetentavel ? undefined : <Button color="inherit" size="small" onClick={() => void pesquisarVenda()}>Tentar novamente</Button>}>
                        {erro}
                    </Alert>}
                    {pendente && !consulta && <Alert severity="warning" role="status">
                        Tentativa pendente da venda #{pendente.pedido.vendaId}. Valor reconhecido previsto {moeda(pendente.valorReconhecidoPrevisto)}. Reenviará somente os mesmos itens, destinos e a mesma chave de idempotência.
                        <Box component="ul" sx={{ mb: 0 }}>{pendente.itensResumo.map(item => <Typography component="li" variant="body2" key={item.itemVendaId}>
                            {item.produto} · {quantidade(item.quantidade)} · {moeda(item.valor)} · {item.condicao === "AVARIADO" ? "Avariado" : "Próprio para revenda"}
                        </Typography>)}</Box>
                    </Alert>}
                    {carregando && <LoadingState tamanho="pequeno" mensagem="Consultando elegibilidade da venda…" />}
                    {consulta && <Box>
                        <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ mb: 1.5, justifyContent: "space-between" }}>
                            <Typography component="h2" variant="subtitle1" sx={{ fontWeight: 650 }}>
                                Venda #{consulta.vendaId}
                                {consulta.situacaoDevolucao !== "NENHUMA" && <Typography component="span" variant="body2" color="text.secondary" sx={{ ml: 1 }}>
                                    · devolução {consulta.situacaoDevolucao === "TOTAL" ? "total" : "parcial"} registrada
                                </Typography>}
                            </Typography>
                            <Typography variant="body2" color="text.secondary" aria-live="polite">
                                {itensSelecionados.length} {itensSelecionados.length === 1 ? "item selecionado" : "itens selecionados"}
                            </Typography>
                        </Stack>
                        {!consulta.elegivel && <Alert severity="warning" sx={{ mb: 2 }}>
                            <Typography variant="body2" sx={{ mb: consulta.bloqueios.length ? 0.5 : 0 }}>Esta venda ou seus itens possuem restrições para devolução:</Typography>
                            <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
                                {consulta.bloqueios.map((bloqueio, index) => <Typography component="li" key={`${index}-${bloqueio}`} variant="body2">{bloqueio}</Typography>)}
                            </Box>
                        </Alert>}
                        {consulta.itens.length ? <TableContainer sx={{ border: 1, borderColor: "divider", borderRadius: 1.5, maxHeight: 420 }}>
                            <Table size="small" stickyHeader aria-label={`Itens elegíveis da venda ${consulta.vendaId}`} sx={{ minWidth: 860 }}>
                                <TableHead><TableRow>
                                    <TableCell>Produto e quantidades</TableCell><TableCell align="right">Valor restante</TableCell>
                                    <TableCell align="right" sx={{ width: 175 }}>Quantidade</TableCell><TableCell sx={{ width: 210 }}>Condição</TableCell>
                                </TableRow></TableHead>
                                <TableBody>{consulta.itens.map(item => {
                                    const selecionado = quantidades[item.itemVendaId] !== undefined;
                                    const semSaldo = item.quantidadeRestante <= 0;
                                    const desabilitado = !consulta.elegivel || semSaldo;
                                    return <TableRow key={item.itemVendaId} hover>
                                        <TableCell>
                                            <Stack spacing={0.5}>
                                                <FormControlLabel control={<Checkbox checked={selecionado} disabled={desabilitado || !!pendente}
                                                    onChange={e => alterarSelecao(item.itemVendaId, e.target.checked, item.quantidadeRestante)}
                                                    slotProps={{ input: { "aria-label": `Selecionar ${item.produto} para devolução` } }} />}
                                                    label={<Typography variant="body2" sx={{ fontWeight: 600 }}>{item.produto}</Typography>} />
                                                <Typography variant="caption" color="text.secondary">
                                                    Vendida {quantidade(item.quantidadeOriginal)} · devolvida {quantidade(item.quantidadeDevolvida)} · disponível {quantidade(item.quantidadeRestante)}
                                                </Typography>
                                                <Typography variant="caption" color="text.secondary">
                                                    Elegível {moeda(item.valorElegivelOriginal)} · devolvido {moeda(item.valorDevolvido)}
                                                </Typography>
                                            </Stack>
                                        </TableCell>
                                        <TableCell align="right">{moeda(item.valorRestante)}</TableCell>
                                        <TableCell align="right">
                                            <CampoQuantidade label="Quantidade" size="small" value={quantidades[item.itemVendaId] ?? ""}
                                                onValueChange={valor => alterarQuantidade(item.itemVendaId, valor, item.quantidadeRestante)}
                                                maximo={item.quantidadeRestante} minimo={0.001} casas={3} disabled={!selecionado || desabilitado || !!pendente} />
                                        </TableCell>
                                        <TableCell>
                                            <TextField select size="small" fullWidth label="Condição do produto"
                                                value={condicoes[item.itemVendaId] ?? ""} disabled={!selecionado || desabilitado || !!pendente}
                                                onChange={e => setCondicoes(atual => ({ ...atual, [item.itemVendaId]: e.target.value as CondicaoDevolucao | "" }))}>
                                                <MenuItem value="PROPRIO_PARA_REVENDA">Próprio para revenda</MenuItem>
                                                <MenuItem value="AVARIADO">Avariado</MenuItem>
                                            </TextField>
                                        </TableCell>
                                    </TableRow>;
                                })}</TableBody>
                            </Table>
                        </TableContainer> : <Alert severity="info">A venda não possui itens para apresentar.</Alert>}
                        <Stack spacing={2} sx={{ mt: 2 }}>
                            <TextField label="Motivo da devolução" value={motivo} disabled={!!pendente} onChange={e => setMotivo(e.target.value)}
                                multiline minRows={2} maxRows={4} slotProps={{ htmlInput: { maxLength: 500 } }} helperText={`${motivo.length}/500 caracteres`} />
                            <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { sm: "center" } }}>
                                {pendente ? <Typography variant="body2" color="text.secondary">Sessão #{pendente.pedido.sessaoCaixaId} da tentativa original; o backend verificará o resultado idempotente.</Typography>
                                    : carregandoSessoes ? <LoadingState tamanho="pequeno" mensagem="Consultando sua sessão de Caixa…" />
                                    : <TextField select size="small" label="Sessão atual de Caixa" value={sessaoId}
                                        onChange={e => setSessaoId(e.target.value)} sx={{ minWidth: { sm: 320 } }} disabled={!autorizado || !sessoes.length || !!pendente}>
                                        {sessoes.map(item => <MenuItem key={item.sessaoId} value={String(item.sessaoId)}>
                                            {item.descricaoCaixa} · sessão #{item.sessaoId}
                                        </MenuItem>)}
                                    </TextField>}
                                {sessaoSelecionada && <Typography variant="body2" color="text.secondary">
                                    Aberta por {sessaoSelecionada.operadorAbertura.nome}. O saldo disponível será validado pelo Caixa ao confirmar.
                                </Typography>}
                            </Stack>
                            {erroSessoes && <Alert severity="error" role="alert" action={<Button color="inherit" size="small" onClick={() => {
                                setCarregandoSessoes(true); setErroSessoes(""); setTentativaSessoes(v => v + 1);
                            }}>Tentar novamente</Button>}>{erroSessoes}</Alert>}
                            {!pendente && !carregandoSessoes && !erroSessoes && !sessoes.length && <Alert severity="warning">Não há sessão de Caixa aberta pelo seu usuário. Abra uma sessão para reembolsar em dinheiro.</Alert>}
                        </Stack>
                        {!!itensSelecionados.length && <Stack spacing={1.5} sx={{ mt: 2, p: 2, border: 1, borderColor: "divider", borderRadius: 1.5, bgcolor: "background.default" }}>
                            <Typography component="h3" variant="subtitle2" sx={{ fontWeight: 700 }}>Resumo financeiro da devolução</Typography>
                            <Stack component="dl" spacing={0.75} sx={{ m: 0 }}>
                                <Stack direction="row" sx={{ justifyContent: "space-between" }}>
                                    <Typography component="dt" variant="body2" color="text.secondary">Valor reconhecido (itens selecionados)</Typography>
                                    <Typography component="dd" variant="body2" sx={{ m: 0, fontWeight: 600 }}>{moeda(reconhecido)}</Typography>
                                </Stack>
                                <Stack direction="row" sx={{ justifyContent: "space-between" }}>
                                    <Typography component="dt" variant="body2" color="text.secondary">Abatimento automático da dívida da venda</Typography>
                                    <Typography component="dd" variant="body2" sx={{ m: 0, fontWeight: 600 }}>− {moeda(abatimento)}</Typography>
                                </Stack>
                                <Stack direction="row" sx={{ justifyContent: "space-between" }}>
                                    <Typography component="dt" variant="body2" color="text.secondary">Restauração automática de crédito consumido</Typography>
                                    <Typography component="dd" variant="body2" sx={{ m: 0, fontWeight: 600 }}>− {moeda(restauracao)}</Typography>
                                </Stack>
                                <Stack direction="row" sx={{ justifyContent: "space-between", borderTop: 1, borderColor: "divider", pt: 0.75 }}>
                                    <Typography component="dt" variant="body2">Excedente disponível para destino</Typography>
                                    <Typography component="dd" variant="body2" sx={{ m: 0, fontWeight: 700 }}>{moeda(excedente)}</Typography>
                                </Stack>
                            </Stack>
                            <Stack direction={{ xs: "column", sm: "row" }} spacing={1.5}>
                                <TextField label="Reembolso (R$)" size="small" value={valorReembolsoTexto} disabled={!!pendente}
                                    onChange={e => { tocarDestinos(); setValorReembolsoTexto(e.target.value); }}
                                    slotProps={{ htmlInput: { inputMode: "decimal", "aria-label": "Valor do reembolso" } }}
                                    sx={{ width: { xs: "100%", sm: 170 } }} />
                                <TextField select label="Meio do reembolso" size="small" value={meioReembolso} disabled={!!pendente || reembolsoNum <= 0}
                                    onChange={e => { tocarDestinos(); setMeioReembolso(e.target.value as MeioReembolso); }}
                                    sx={{ minWidth: { xs: "100%", sm: 260 } }}>
                                    {(Object.keys(ROTULOS_MEIO) as MeioReembolso[]).map(meio => <MenuItem key={meio} value={meio}>{ROTULOS_MEIO[meio]}</MenuItem>)}
                                </TextField>
                                <TextField label="Crédito ao cliente (R$)" size="small" value={valorCreditoTexto} disabled={!!pendente || !possuiCliente}
                                    onChange={e => { tocarDestinos(); setValorCreditoTexto(e.target.value); }}
                                    slotProps={{ htmlInput: { inputMode: "decimal", "aria-label": "Valor de crédito ao cliente" } }}
                                    helperText={!possuiCliente ? "A venda não possui cliente identificado; o crédito só pode ser gerado para vendas com cliente." : undefined}
                                    sx={{ width: { xs: "100%", sm: 190 } }} />
                            </Stack>
                            {!pendente && !destinosFecham && <Alert severity="warning">A soma do reembolso e do crédito deve fechar o excedente de {moeda(excedente)}.</Alert>}
                            {!pendente && destinosFecham && reembolsoNum > 0 && meioReembolso && meioReembolso !== "DINHEIRO"
                                && <Alert severity="info">Reembolso por {ROTULOS_MEIO[meioReembolso].split(" (")[0]} fica <strong>pendente</strong> até a confirmação efetiva; nenhuma liquidação é registrada agora.</Alert>}
                            {!pendente && <Typography variant="caption" color="text.secondary">
                                As compensações automáticas (dívida e crédito consumido) são calculadas pelo backend na confirmação; os valores acima são a referência desta tela.
                            </Typography>}
                        </Stack>}
                        {!!itensSelecionados.length && <Alert severity="info" sx={{ mt: 2 }}>
                            Somente produtos próprios para revenda com baixa histórica válida retornarão ao estoque disponível; produtos avariados não aumentam o saldo e produtos sem controle não geram movimento físico.
                            Nenhuma devolução será registrada até a confirmação explícita.
                        </Alert>}
                    </Box>}
                    {!consulta && !carregando && !erro && <Box sx={{ py: 2 }}>
                        <Typography variant="body2" color="text.secondary">A consulta mostra os limites históricos da venda. Ela não altera estoque, caixa ou financeiro.</Typography>
                    </Box>}
                </Stack>
            </DialogContent>
            <DialogActions sx={{ px: 3, py: 1.5 }}>
                <Button onClick={onClose} disabled={salvando}>Fechar</Button>
                <Button variant="contained" disabled={!autorizado || (!consulta && !pendente) || (!pendente && (!consulta?.elegivel || !itensValidos || !destinosValidos ||
                    carregandoSessoes || !sessaoSelecionada || !motivo.trim() || !itensSelecionados.length)) || salvando}
                    onClick={() => { setErroConfirmacao(""); setConfirmacaoAberta(true); }}>
                    {pendente ? "Revisar tentativa salva" : "Revisar devolução"}
                </Button>
            </DialogActions>
        </Dialog>
        <Dialog open={confirmacaoAberta} onClose={salvando ? undefined : () => setConfirmacaoAberta(false)} fullWidth maxWidth="sm"
            aria-labelledby="confirmar-devolucao-titulo">
            <DialogTitle id="confirmar-devolucao-titulo">Confirmar devolução da venda #{pedido?.vendaId}?</DialogTitle>
            <DialogContent dividers>
                <Stack spacing={1.5}>
                    <Typography>Confira os itens e os destinos financeiros antes de efetivar. Esta operação preserva a venda original e não emite documento fiscal.</Typography>
                    <Box component="ul" sx={{ my: 0, pl: 2.5 }}>
                        {(pendente?.itensResumo ?? itensSelecionados.map(item => {
                            const q = numeroDecimal(quantidades[item.itemVendaId], 3) ?? 0;
                            return { itemVendaId: item.itemVendaId, produto: item.produto, quantidade: q,
                                valor: estimarValor(item, q), condicao: condicoes[item.itemVendaId] as CondicaoDevolucao };
                        })).map(item => <Typography component="li" key={item.itemVendaId} variant="body2">
                            {item.produto} · {quantidade(item.quantidade)} · {moeda(item.valor)} · {item.condicao === "AVARIADO" ? "Avariado" : "Próprio para revenda"}
                        </Typography>)}
                    </Box>
                    <Stack component="dl" spacing={0.5} sx={{ m: 0 }}>
                        <Typography component="div" variant="body2"><strong>Reconhecido:</strong> {moeda(pendente?.valorReconhecidoPrevisto ?? reconhecido)}</Typography>
                        {!pendente && <Typography component="div" variant="body2"><strong>Abatimento da dívida:</strong> {moeda(abatimento)} · <strong>Restauração de crédito:</strong> {moeda(restauracao)}</Typography>}
                        <Typography component="div" variant="body2"><strong>Reembolso:</strong> {moeda(pendente?.pedido.valorReembolso ?? reembolsoNum)}
                            {(pendente?.pedido.meioReembolso ?? meioReembolso) ? ` via ${ROTULOS_MEIO[(pendente?.pedido.meioReembolso ?? meioReembolso) as MeioReembolso]}` : ""}</Typography>
                        <Typography component="div" variant="body2"><strong>Crédito ao cliente:</strong> {moeda(pendente?.pedido.valorCredito ?? creditoNum)}</Typography>
                        <Typography component="div" variant="body2"><strong>Motivo:</strong> {pedido?.motivo}</Typography>
                        <Typography component="div" variant="body2"><strong>Sessão de Caixa:</strong> {sessaoSelecionada
                            ? `${sessaoSelecionada.descricaoCaixa} · #${sessaoSelecionada.sessaoId}`
                            : `#${pedido?.sessaoCaixaId} · sessão da tentativa original`}</Typography>
                    </Stack>
                    <Alert severity="warning">
                        {pendente
                            ? <>Tentativa salva: repetir este mesmo pedido consultará o resultado existente ou permitirá nova validação pelo backend, sem mudar a chave. O Caixa revalidará sessão e saldo; estoque elegível segue a condição registrada.</>
                            : reembolsoNum > 0 && meioReembolso === "DINHEIRO"
                                ? <>Será registrado reembolso em dinheiro de <strong>{moeda(reembolsoNum)}</strong> na sessão atual. O sistema validará o saldo disponível. Produtos próprios para revenda elegíveis retornam ao estoque; avariados não aumentam o saldo.</>
                                : <>O valor reconhecido será compensado conforme os destinos revisados. Reembolso externo fica pendente até confirmação; crédito ao cliente fica disponível para compras futuras.</>}
                    </Alert>
                    {erroConfirmacao && <Alert severity={bloqueadaComercialmente ? "info" : "error"} role="alert"
                        action={retryConfirmacao ? <Button color="inherit" size="small" disabled={salvando} onClick={() => void confirmar()}>Tentar novamente</Button> : undefined}>
                        {erroConfirmacao}
                    </Alert>}
                </Stack>
            </DialogContent>
            <DialogActions>
                <Button disabled={salvando} onClick={() => setConfirmacaoAberta(false)}>Voltar</Button>
                <Button variant="contained" color="warning" disabled={salvando || !pedido}
                    onClick={() => void confirmar()}>{salvando ? "Confirmando…" : "Confirmar devolução"}</Button>
            </DialogActions>
        </Dialog>
    </>;
}
