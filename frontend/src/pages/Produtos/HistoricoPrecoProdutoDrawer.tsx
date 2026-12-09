import { useEffect, useState } from "react";
import {
    Alert,
    Box,
    Button,
    Chip,
    Divider,
    Drawer,
    IconButton,
    Pagination,
    Skeleton,
    Stack,
    Tab,
    Tabs,
    Typography,
} from "@mui/material";
import ArrowForwardRoundedIcon from "@mui/icons-material/ArrowForwardRounded";
import CloseRoundedIcon from "@mui/icons-material/CloseRounded";
import { formatarDataHora } from "../../utils/dataHora";
import {
    consultarHistoricoPrecos,
    type HistoricoPrecoProduto,
    type TipoFiltroHistoricoPreco,
} from "../../services/produtoService";

type Props = {
    produtoId: number | null;
    aberto: boolean;
    onFechar: () => void;
};

const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const origemLabel: Record<string, string> = {
    CADASTRO_PRODUTO: "Cadastro do produto",
    ENTRADA_MERCADORIA_MANUAL: "Entrada de mercadoria",
    ENTRADA_MERCADORIA_XML: "Entrada por XML de NF-e",
};

function variacaoLabel(valor: number | null) {
    if (valor == null) return "Variação não aplicável";
    const sinal = valor > 0 ? "+" : "";
    return `${sinal}${valor.toLocaleString("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
}

export default function HistoricoPrecoProdutoDrawer(props: Props) {
    return <HistoricoPrecoConteudo key={props.produtoId} {...props} />;
}

function HistoricoPrecoConteudo({ produtoId, aberto, onFechar }: Props) {
    const [tipo, setTipo] = useState<TipoFiltroHistoricoPreco>("TODOS");
    const [page, setPage] = useState(0);
    const [dados, setDados] = useState<HistoricoPrecoProduto | null>(null);
    const [consultaConcluida, setConsultaConcluida] = useState("");
    const [erro, setErro] = useState("");
    const [tentativa, setTentativa] = useState(0);

    const consultaAtual = `${aberto}:${produtoId}:${tipo}:${page}:${tentativa}`;
    const carregando = aberto && consultaConcluida !== consultaAtual;

    useEffect(() => {
        if (!aberto || produtoId == null) return;
        const controle = new AbortController();
        consultarHistoricoPrecos(produtoId, tipo, page, 10, controle.signal)
            .then(resposta => {
                if (!controle.signal.aborted) { setDados(resposta); setErro(""); }
            })
            .catch(() => {
                if (!controle.signal.aborted) setErro("Não foi possível carregar o histórico. Tente novamente.");
            })
            .finally(() => {
                if (!controle.signal.aborted) setConsultaConcluida(consultaAtual);
            });
        return () => controle.abort();
    }, [aberto, produtoId, tipo, page, tentativa, consultaAtual]);

    return (
        <Drawer
            anchor="right"
            open={aberto}
            onClose={onFechar}
            ModalProps={{ keepMounted: true }}
            sx={theme => ({
                zIndex: theme.zIndex.modal + 1,
                "& .MuiDrawer-paper": {
                    width: { xs: "100vw", sm: 480 },
                    maxWidth: "100%",
                    bgcolor: "background.default",
                    color: "text.primary",
                },
            })}
        >
            <Box role="dialog" aria-modal="true" aria-labelledby="historico-preco-titulo"
                sx={{ display: "flex", flexDirection: "column", height: "100dvh", minHeight: 0 }}>
                <Box component="header" sx={{ display: "flex", alignItems: "center", justifyContent: "space-between",
                    px: 2, py: 1.5, borderBottom: 1, borderColor: "divider" }}>
                    <Typography id="historico-preco-titulo" variant="h6" sx={{ fontWeight: 650 }}>
                        Histórico de preços
                    </Typography>
                    <IconButton aria-label="Fechar histórico de preços" onClick={onFechar} edge="end">
                        <CloseRoundedIcon />
                    </IconButton>
                </Box>

                <Box sx={{ flex: 1, minHeight: 0, overflowY: "auto", px: 2, py: 2 }}>
                    {erro && <Alert severity="error" action={
                        <Button color="inherit" size="small" onClick={() => setTentativa(v => v + 1)}>Tentar novamente</Button>
                    }>{erro}</Alert>}

                    {dados && <>
                        <Typography variant="subtitle1" sx={{ fontWeight: 650, mb: 0.25 }}>
                            {dados.produtoNome}
                        </Typography>
                        {dados.codigoInterno && <Typography variant="caption" color="text.secondary">
                            Código {dados.codigoInterno}
                        </Typography>}

                        <Box sx={{ mt: 1.5, p: 1.5, border: 1, borderColor: "divider", borderRadius: 2,
                            bgcolor: "background.paper" }}>
                            <Typography variant="caption" color="text.secondary">Preços atuais salvos</Typography>
                            <Box sx={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 1.5, mt: 0.75 }}>
                                <Box>
                                    <Typography variant="caption" color="text.secondary">Custo</Typography>
                                    <Typography variant="body2" sx={{ fontWeight: 650, fontVariantNumeric: "tabular-nums" }}>
                                        {moeda.format(dados.precoCustoAtual)}
                                    </Typography>
                                </Box>
                                <Box>
                                    <Typography variant="caption" color="text.secondary">Venda</Typography>
                                    <Typography variant="body2" sx={{ fontWeight: 650, fontVariantNumeric: "tabular-nums" }}>
                                        {moeda.format(dados.precoVendaAtual)}
                                    </Typography>
                                </Box>
                            </Box>
                        </Box>

                        <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "center", mt: 2, mb: 0.5 }}>
                            <Typography variant="subtitle2">Alterações</Typography>
                            <Typography variant="caption" color="text.secondary">
                                {dados.ultimaAlteracaoEm ? `Última: ${formatarDataHora(dados.ultimaAlteracaoEm)}` : ""}
                            </Typography>
                        </Stack>
                    </>}

                    <Tabs value={tipo} onChange={(_, value: TipoFiltroHistoricoPreco) => {
                        setTipo(value);
                        setPage(0);
                    }} aria-label="Filtrar histórico de preços" variant="fullWidth">
                        <Tab value="TODOS" label="Todos" />
                        <Tab value="CUSTO" label="Custo" />
                        <Tab value="VENDA" label="Venda" />
                    </Tabs>

                    {carregando && !dados && <Stack spacing={1.5} sx={{ pt: 2 }} aria-label="Carregando histórico de preços">
                        <Skeleton variant="rounded" height={94} />
                        <Skeleton variant="text" width="68%" />
                        <Skeleton variant="rounded" height={106} />
                    </Stack>}

                    {!carregando && !erro && dados?.historico.totalItems === 0 && (
                        <Box sx={{ py: 5, textAlign: "center" }}>
                            <Typography variant="subtitle2">
                                {tipo === "CUSTO" ? "Nenhuma alteração de custo registrada" :
                                    tipo === "VENDA" ? "Nenhuma alteração de venda registrada" : "Nenhuma alteração registrada"}
                            </Typography>
                            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                                {tipo === "TODOS"
                                    ? "Os preços atuais aparecem acima. Alterações anteriores ao início deste histórico não são reconstruídas."
                                    : "Os preços atuais aparecem acima. Consulte Todos para ver outras alterações registradas."}
                            </Typography>
                        </Box>
                    )}

                    {dados && dados.historico.items.length > 0 && <>
                        <Box component="ol" aria-live="polite" sx={{ listStyle: "none", p: 0, m: 0 }}>
                            {dados.historico.items.map((item, index) => <Box component="li" key={item.id}>
                                {index > 0 && <Divider />}
                                <Box sx={{ py: 1.5 }}>
                                    <Stack direction="row" spacing={1} sx={{ justifyContent: "space-between", alignItems: "center" }}>
                                        <Chip size="small" label={item.tipo === "CUSTO_CALCULADO" ? "Custo calculado" :
                                            item.tipo === "CUSTO" ? "Custo" : "Venda"}
                                            color={item.tipo === "VENDA" ? "primary" : "default"} />
                                        <Typography variant="caption" color="text.secondary" sx={{ fontVariantNumeric: "tabular-nums" }}>
                                            {formatarDataHora(item.dataHora)}
                                        </Typography>
                                    </Stack>
                                    <Stack direction="row" spacing={0.75} sx={{ alignItems: "center", mt: 1 }}>
                                        <Typography variant="body2" color="text.secondary" sx={{ fontVariantNumeric: "tabular-nums" }}>
                                            {moeda.format(item.valorAnterior)}
                                        </Typography>
                                        <ArrowForwardRoundedIcon aria-hidden="true" fontSize="small" color="action" />
                                        <Typography variant="body2" sx={{ fontWeight: 650, fontVariantNumeric: "tabular-nums" }}>
                                            {moeda.format(item.valorNovo)}
                                        </Typography>
                                        <Typography variant="caption" color="text.secondary" sx={{ ml: "auto !important" }}>
                                            {variacaoLabel(item.variacaoPercentual)}
                                        </Typography>
                                    </Stack>
                                    <Typography variant="caption" color="text.secondary" component="p" sx={{ mt: 0.75 }}>
                                        {item.usuario} · {origemLabel[item.origem] ?? "Outra operação"}
                                    </Typography>
                                    {item.motivo && <Typography variant="caption" color="text.secondary" component="p">
                                        Motivo: {item.motivo}
                                    </Typography>}
                                    {(item.componentesResponsaveis ?? []).length > 0 && <Typography variant="caption" color="text.secondary" component="p">
                                        Componentes: {(item.componentesResponsaveis ?? []).map(componente =>
                                            `#${componente.id} ${componente.nome}`).join(", ")}
                                    </Typography>}
                                </Box>
                            </Box>)}
                        </Box>
                        {dados.historico.totalPages > 1 && <Stack direction="row" spacing={1}
                            sx={{ justifyContent: "space-between", alignItems: "center", pt: 1.5, borderTop: 1, borderColor: "divider" }}>
                            <Typography variant="caption" color="text.secondary">
                                {page * dados.historico.size + 1}–{Math.min((page + 1) * dados.historico.size, dados.historico.totalItems)} de {dados.historico.totalItems}
                            </Typography>
                            <Pagination aria-label="Páginas do histórico de preços" count={dados.historico.totalPages}
                                page={page + 1} onChange={(_, value) => setPage(value - 1)} size="small" />
                        </Stack>}
                    </>}
                </Box>
            </Box>
        </Drawer>
    );
}
