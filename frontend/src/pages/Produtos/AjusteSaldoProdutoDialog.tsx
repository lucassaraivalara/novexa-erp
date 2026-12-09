import { useState } from "react";
import { Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, Typography } from "@mui/material";
import { CampoQuantidade } from "../../components/ui/CampoDecimal";
import CampoTexto from "../../components/ui/CampoTexto";
import { lerConflitoEstoqueDesatualizado, obterMensagemEstoque, registrarAjuste, type MovimentacaoEstoque } from "../../services/estoqueService";
import type { Produto } from "../../types/produto";
import { numeroDecimal } from "../../utils/numeroFormulario";
import { quantidadeComUnidade, saldoFisicoOperacional } from "../Estoque/estoqueRegras";

type AjusteSaldoProdutoDialogProps = {
    produto: Produto;
    ultimaMovimentacaoIdEsperada: number;
    onClose: () => void;
    onAtualizado: (movimentacao: MovimentacaoEstoque) => void;
};

export default function AjusteSaldoProdutoDialog({ produto, ultimaMovimentacaoIdEsperada, onClose, onAtualizado }: AjusteSaldoProdutoDialogProps) {
    const [saldoAtual, setSaldoAtual] = useState(() => saldoFisicoOperacional(produto));
    const [movimentacaoEsperadaId, setMovimentacaoEsperadaId] = useState(ultimaMovimentacaoIdEsperada);
    const composto = Boolean(produto.composto);
    const [quantidade, setQuantidade] = useState(composto ? "0" : saldoAtual.toFixed(3).replace(".", ","));
    const [motivo, setMotivo] = useState("");
    const [erro, setErro] = useState("");
    const [salvando, setSalvando] = useState(false);
    const [conflitoDetectado, setConflitoDetectado] = useState(false);
    const valor = numeroDecimal(quantidade, 3);
    const saldoResultante = composto ? 0 : valor !== null && valor >= 0 ? valor : null;

    async function confirmar() {
        if (salvando) return;
        if (saldoResultante === null) {
            setErro("Informe um saldo final válido, a partir de zero, com até três casas decimais.");
            return;
        }
        if (motivo.trim().length > 255) {
            setErro("O motivo deve ter até 255 caracteres.");
            return;
        }
        setSalvando(true);
        setErro("");
        try {
            const movimentacao = await registrarAjuste({
                produtoId: produto.id,
                quantidade: saldoResultante,
                saldoEsperado: saldoAtual,
                ultimaMovimentacaoIdEsperada: movimentacaoEsperadaId,
                ...(motivo.trim() ? { motivo: motivo.trim() } : {}),
            });
            onAtualizado(movimentacao);
        } catch (e) {
            const conflito = lerConflitoEstoqueDesatualizado(e);
            if (conflito) {
                setSaldoAtual(conflito.saldoAtual);
                setMovimentacaoEsperadaId(conflito.ultimaMovimentacaoId);
                setConflitoDetectado(true);
                setErro(`${conflito.detail} Saldo atual: ${quantidadeComUnidade(conflito.saldoAtual, produto.unidadeMedida)}. Revise o saldo final e confirme novamente.`);
            } else {
                setErro(obterMensagemEstoque(e, "Não foi possível ajustar o saldo. Revise o saldo e o histórico antes de tentar novamente."));
            }
        } finally {
            setSalvando(false);
        }
    }

    return <Dialog open onClose={salvando ? undefined : onClose} fullWidth maxWidth="xs" aria-labelledby="produto-ajuste-saldo-titulo">
        <DialogTitle id="produto-ajuste-saldo-titulo">{composto ? "Regularizar saldo residual" : "Ajustar saldo"}</DialogTitle>
        <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
                <Box sx={{ overflowWrap: "anywhere" }}>
                    <Typography sx={{ fontWeight: 600 }}>{produto.nome}</Typography>
                    <Typography variant="caption" color="text.secondary">{produto.codigoInterno ? `Código ${produto.codigoInterno}` : `Produto #${produto.id}`}</Typography>
                </Box>
                <Box sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", sm: "repeat(3, minmax(0, 1fr))" }, gap: 1, p: 1.5, bgcolor: "action.hover", borderRadius: 1 }}>
                    <Box><Typography variant="caption" color="text.secondary">Saldo atual</Typography><Typography variant="body2" sx={{ fontWeight: 600, fontVariantNumeric: "tabular-nums" }}>{quantidadeComUnidade(saldoAtual, produto.unidadeMedida)}</Typography></Box>
                    <Box><Typography variant="caption" color="text.secondary">Saldo final pretendido</Typography><Typography variant="body2" sx={{ fontWeight: 600, fontVariantNumeric: "tabular-nums" }}>{saldoResultante === null ? "—" : quantidadeComUnidade(saldoResultante, produto.unidadeMedida)}</Typography></Box>
                    <Box role="status"><Typography variant="caption" color="text.secondary">Saldo resultante previsto</Typography><Typography variant="body2" sx={{ fontWeight: 600, fontVariantNumeric: "tabular-nums" }}>{saldoResultante === null ? "—" : quantidadeComUnidade(saldoResultante, produto.unidadeMedida)}</Typography></Box>
                </Box>
                {composto ? <Alert severity="info">A disponibilidade do Kit/Combo continua calculada pelos componentes. Esta ação apenas zera o saldo físico residual, conforme a regra existente.</Alert> : <CampoQuantidade canonico descricaoId="produto-ajuste-saldo-ajuda" autoFocus required label="Novo saldo físico" name="saldoFinal" autoComplete="off" value={quantidade} disabled={salvando} placeholder="Ex.: 1,250" onValueChange={setQuantidade} onKeyDown={e => { if (e.key === "Enter") { e.preventDefault(); void confirmar(); } }} />}
                {!composto && <Typography id="produto-ajuste-saldo-ajuda" variant="caption" color="text.secondary">Informe o total contado, não a diferença. Zero é permitido; até três casas decimais.</Typography>}
                <CampoTexto helperText={`Opcional; registrado no histórico. ${motivo.length}/255 caracteres.`} placeholder="Justifique a movimentação" name="motivo" autoComplete="off" label="Motivo" value={motivo} disabled={salvando} error={motivo.length > 255} onChange={e => setMotivo(e.target.value)} onKeyDown={e => { if (e.key === "Enter" && !e.shiftKey) { e.preventDefault(); void confirmar(); } }} multiline minRows={2} />
                <Alert severity="info">O ajuste é registrado imediatamente no estoque e não salva as alterações pendentes do cadastro.</Alert>
                {erro && <Alert severity={conflitoDetectado ? "warning" : "error"} role="alert">{erro}</Alert>}
            </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={onClose} disabled={salvando}>Cancelar</Button>
            <Button variant="contained" onClick={() => void confirmar()} disabled={salvando || saldoResultante === null || motivo.length > 255}>
                {salvando ? "Registrando…" : conflitoDetectado ? "Confirmar novamente" : composto ? "Zerar saldo residual" : "Confirmar ajuste"}
            </Button>
        </DialogActions>
    </Dialog>;
}
