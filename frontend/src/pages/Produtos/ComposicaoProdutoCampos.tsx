import { useEffect, useState } from "react";
import { Alert, Autocomplete, Box, Button, FormControlLabel, Radio, RadioGroup, Stack, TextField, Typography } from "@mui/material";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import { formatarDataHora } from "../../utils/dataHora";
import type { Produto } from "../../types/produto";
import api from "../../services/api";
import { obterMensagemDaApi, pesquisarProdutos } from "../../services/produtoService";
import { useRemoteSearch } from "../../hooks/useRemoteSearch";
import type { FinalidadeComposicao, LinhaComposicao } from "./composicaoProduto";
import { consumoPorEquivalencia, detectarEquivalenciaAvulsa, unidadeUn } from "./composicaoProduto";
import CampoTexto from "../../components/ui/CampoTexto";
import CampoDecimal, { CampoQuantidade } from "../../components/ui/CampoDecimal";

type Historico = { id: number; versao: number; produtoId: number; nome: string; quantidade: number; fator: number; unidade: string; unidadeEstoque: string; data: string; usuarioId: number };

export default function ComposicaoProdutoCampos({ produtoId, carregarExistente = true, valor, onChange, disabled,
    unidadeProduto, finalidade, onFinalidadeChange, equivalencia, onEquivalenciaChange, nomeProduto, onCriarProduto }: {
    produtoId?: number; carregarExistente?: boolean; valor: LinhaComposicao[] | null; onChange: (linhas: LinhaComposicao[]) => void; disabled: boolean;
    unidadeProduto: string; finalidade: FinalidadeComposicao; onFinalidadeChange: (valor: FinalidadeComposicao) => void;
    equivalencia: string; onEquivalenciaChange: (valor: string) => void; nomeProduto: string; onCriarProduto: () => void;
}) {
    const [opcoes, setOpcoes] = useState<Produto[]>([]);
    const [historico, setHistorico] = useState<Historico[]>([]);
    const [erro, setErro] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const componenteCarregando = Boolean(produtoId && carregarExistente && valor === null);
    const equivalenteSalvo = detectarEquivalenciaAvulsa(valor, unidadeProduto);
    const vendaAvulsa = finalidade === "avulsa" || equivalenteSalvo !== null;
    const origem = valor?.length === 1 ? valor[0] : null;
    const consumo = consumoPorEquivalencia(equivalencia);
    const unidadeOrigemInvalida = (valor?.length ?? 0) === 1 && !unidadeUn(valor?.[0].unidadeEstoque ?? "");
    const podeEscolherAvulsa = unidadeUn(unidadeProduto) && !componenteCarregando && (valor?.length ?? 0) <= 1 && !unidadeOrigemInvalida;
    const busca = useRemoteSearch<Produto>({
        enabled: !disabled && !componenteCarregando,
        search: (termo, signal) => pesquisarProdutos(termo, signal),
        onResults: lista => setOpcoes(lista),
        onError: e => setErro(obterMensagemDaApi(e, "Não foi possível buscar os produtos.")),
    });

    useEffect(() => {
        if (!produtoId || !carregarExistente) return;
        const c = new AbortController();
        api.get<Historico[]>(`/produtos/${produtoId}/composicoes`, { signal: c.signal }).then(r => {
            if (c.signal.aborted) return;
            setHistorico(r.data);
            setErro("");
            const versao = Math.max(0, ...r.data.map(l => l.versao));
            onChange(r.data.filter(l => l.versao === versao).map(l => ({
                ...l, quantidade: String(l.quantidade), fator: String(l.fator),
            })));
        }).catch(e => { if (!c.signal.aborted) setErro(obterMensagemDaApi(e, "Não foi possível consultar a composição. Tente novamente antes de editá-la.")); });
        return () => c.abort();
    }, [produtoId, carregarExistente, tentativa, onChange]);

    useEffect(() => {
        if (equivalenteSalvo === null) return;
        onFinalidadeChange("avulsa");
        if (equivalencia !== String(equivalenteSalvo)) onEquivalenciaChange(String(equivalenteSalvo));
    }, [equivalenteSalvo, equivalencia, onEquivalenciaChange, onFinalidadeChange]);

    function alterar(indice: number, patch: Partial<LinhaComposicao>) {
        onChange((valor ?? []).map((linha, i) => i === indice ? { ...linha, ...patch } : linha));
    }

    function motivoImpedimento(produto: Produto): string | null {
        if (produto.id === produtoId) return "O produto não pode compor a si mesmo.";
        if (produto.composto) return "Kit/Combo não pode ser usado dentro de outra composição.";
        if (!produto.ativo) return "Produto inativo. Reative o cadastro para usá-lo.";
        if (!produto.controlaEstoque) return "O controle de estoque está desativado neste produto.";
        if (vendaAvulsa && !unidadeUn(produto.unidadeMedida)) return "Venda avulsa exige origem com unidade UN.";
        if ((valor ?? []).some(linha => linha.produtoId === produto.id)) return "Este produto já foi incluído.";
        return null;
    }

    function selecionarFinalidade(nova: FinalidadeComposicao) {
        onFinalidadeChange(nova);
        if (nova === "kit") {
            onEquivalenciaChange("");
            return;
        }
        onEquivalenciaChange("");
        if (valor?.length === 1) onChange([{ ...valor[0], quantidade: "", unidade: "UN", fator: "1" }]);
    }

    function alterarEquivalencia(texto: string) {
        const somenteDigitos = texto.replace(/\D/g, "").slice(0, 9);
        onEquivalenciaChange(somenteDigitos);
        if (!origem) return;
        const quantidade = consumoPorEquivalencia(somenteDigitos);
        onChange([{ ...origem, unidade: "UN", quantidade: quantidade ?? "", fator: "1" }]);
    }

    function adicionarProduto(produto: Produto) {
        const impedimento = motivoImpedimento(produto);
        if (impedimento) {
            setErro(impedimento);
            return;
        }
        const linha: LinhaComposicao = {
            produtoId: produto.id, nome: produto.nome, unidadeEstoque: produto.unidadeMedida,
            unidade: vendaAvulsa ? "UN" : produto.unidadeMedida,
            quantidade: vendaAvulsa ? "" : "1", fator: "1", precoCusto: produto.precoCusto, estoqueAtual: produto.estoqueAtual,
        };
        onChange(vendaAvulsa ? [linha] : [...(valor ?? []), linha]);
        if (vendaAvulsa) onEquivalenciaChange("");
        setErro("");
    }

    const opcoesVisiveis = opcoes;
    const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
    const custoEstimado = origem?.precoCusto !== undefined && consumo
        ? Math.round(origem.precoCusto * 100 / Number(equivalencia)) / 100 : null;

    return <Stack component="section" spacing={1.5} sx={{ minWidth: 0 }} aria-label="Composição do produto">
        <Box>
            <Typography component="h3" variant="subtitle1" sx={{ fontWeight: 700 }}>Composição</Typography>
            <Typography variant="body2" color="text.secondary">Defina o que este produto reúne ou de qual produto de estoque ele se origina.</Typography>
        </Box>
        <RadioGroup row aria-label="Finalidade da composição" value={vendaAvulsa ? "avulsa" : finalidade}
            onChange={(_, v) => selecionarFinalidade(v as FinalidadeComposicao)}>
            <FormControlLabel value="kit" control={<Radio size="small" />} label="Kit/Combo"
                disabled={disabled || equivalenteSalvo !== null || componenteCarregando} />
            <FormControlLabel value="avulsa" control={<Radio size="small" />} label="Venda avulsa"
                disabled={disabled || !podeEscolherAvulsa} />
        </RadioGroup>
        {vendaAvulsa && <Alert severity="info">
            Cadastre o produto que será vendido por unidade e selecione aqui a origem do estoque. O preço de venda do produto avulso continua independente.
        </Alert>}
        {vendaAvulsa && <Alert severity="warning">
            <Stack spacing={0.75}>
                <Typography variant="body2">O estoque da origem é exibido como quantidade equivalente na unidade cadastrada e pode ficar fracionado; embalagens fechadas não são contadas separadamente.</Typography>
                <Typography variant="body2">Vendas faturadas de produtos compostos não aceitam devolução; o cancelamento integral funciona. Produtos compostos também não podem ser publicados na Loja Virtual pela regra atual.</Typography>
            </Stack>
        </Alert>}
        {!vendaAvulsa && <Typography variant="body2" color="text.secondary">
            Kit/Combo reúne produtos para vender em conjunto. A disponibilidade e o custo são calculados pelos componentes; cada quantidade × fator indica o consumo na unidade de estoque.
        </Typography>}
        {erro && <Alert severity="error" action={produtoId && valor === null ? <Button type="button" onClick={() => setTentativa(n => n + 1)}>Tentar novamente</Button> : undefined}>{erro}</Alert>}
        <Autocomplete options={opcoesVisiveis} value={null} inputValue={busca.term} disabled={disabled || componenteCarregando}
            loading={busca.loading} filterOptions={x => x}
            getOptionLabel={p => `${p.nome} · ${p.codigoInterno ?? p.id} · ${p.unidadeMedida}`}
            onInputChange={(_, texto) => busca.setTerm(texto)}
            onChange={(_, p) => { if (p) adicionarProduto(p); busca.setTerm(""); }}
            noOptionsText={busca.loading ? "Buscando…" : vendaAvulsa ? "Nenhum produto encontrado. Confira se está ativo, controla estoque e usa unidade UN." : "Busque pelo nome, código ou EAN para consultar os critérios de uso."}
            getOptionDisabled={produto => Boolean(motivoImpedimento(produto))}
            renderOption={(props, produto) => {
                const impedimento = motivoImpedimento(produto);
                const { key, ...optionProps } = props;
                return <li key={key} {...optionProps}>
                    <Stack spacing={0.25} sx={{ minWidth: 0, py: 0.25 }}>
                        <Typography variant="body2">{produto.nome} · {produto.codigoInterno ?? produto.id} · {produto.unidadeMedida}</Typography>
                        {impedimento && <Typography variant="caption" color="text.secondary">{impedimento}</Typography>}
                    </Stack>
                </li>;
            }}
            renderInput={params => <CampoTexto {...params}
                label={vendaAvulsa ? "Produto de origem, com estoque em UN" : "Adicionar produto ao Kit/Combo"}
                placeholder="Busque por nome, código ou EAN…" name="buscaComponente" autoComplete="off"
                helperText={vendaAvulsa ? "Somente produtos ativos, simples, com estoque controlado e da mesma empresa." : "Produtos ativos, simples, com estoque controlado e da mesma empresa."} />} />
        <Button type="button" size="small" variant="outlined" startIcon={<AddRoundedIcon />} onClick={onCriarProduto}
            disabled={disabled || componenteCarregando} sx={{ alignSelf: "flex-start", textTransform: "none" }}>
            Cadastrar novo produto
        </Button>
        {vendaAvulsa && origem && <Stack spacing={1} sx={{ p: 1.5, border: 1, borderColor: "divider", borderRadius: 2, bgcolor: "action.hover" }}>
            <Typography variant="subtitle2">Equivalência da origem</Typography>
            <TextField label="Unidades avulsas obtidas de 1 origem" name="equivalenciaUnidadesDerivadas" value={equivalencia}
                onChange={e => alterarEquivalencia(e.target.value)} disabled={disabled} error={Boolean(equivalencia && !consumo)}
                slotProps={{ htmlInput: { inputMode: "numeric", pattern: "[0-9]*", maxLength: 9 } }}
                helperText={equivalencia && !consumo ? "A divisão não cabe exatamente em 3 casas decimais. Tente 10 ou 20 unidades." : "Informe um número inteiro, por exemplo 20 palheiros por maço."} />
            {equivalencia && consumo && <>
                <Typography variant="body2">1 {origem.nome} gera {equivalencia} unidades de {nomeProduto || "produto avulso"}.</Typography>
                <Typography variant="body2">Cada venda consome {consumo.replace(".", ",")} UN da origem.</Typography>
                {custoEstimado !== null && <Typography variant="body2">Custo proporcional estimado: {moeda.format(custoEstimado)} por unidade. O valor final é calculado pelo cadastro.</Typography>}
            </>}
            {!unidadeUn(unidadeProduto) && <Typography role="alert" variant="body2" color="error">Defina a unidade deste produto como UN na aba Preços e estoque.</Typography>}
            <Button type="button" size="small" color="inherit" onClick={() => { onChange([]); onFinalidadeChange("kit"); onEquivalenciaChange(""); }}
                sx={{ alignSelf: "flex-start", textTransform: "none" }}>
                Remover origem e voltar para Kit/Combo
            </Button>
        </Stack>}
        {!vendaAvulsa && (valor ?? []).map((linha, i) => <Box key={linha.produtoId} sx={{ borderBottom: 1, borderColor: "divider", pb: 1.5 }}>
            <Typography variant="body2" sx={{ fontWeight: 600, overflowWrap: "anywhere", mb: 1 }}>{linha.nome} · estoque em {linha.unidadeEstoque}</Typography>
            <Stack sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", sm: "repeat(3, minmax(0, 1fr)) auto" }, gap: 1 }}>
                <CampoQuantidade canonico label="Quantidade" name={`quantidadeComponente${i}`} value={linha.quantidade} disabled={disabled}
                    onValueChange={v => alterar(i, { quantidade: v })} placeholder="Ex.: 1,250…" helperText="Quantidade positiva. Até 3 casas decimais." />
                <CampoTexto label="Unidade informada" placeholder="Ex.: UN, KG, CX…" name={`unidadeComponente${i}`} value={linha.unidade} disabled={disabled}
                    onChange={e => alterar(i, { unidade: e.target.value })} slotProps={{ htmlInput: { maxLength: 10 } }} />
                <CampoDecimal canonico casas={6} label={`Fator para ${linha.unidadeEstoque}`} name={`fatorComponente${i}`} value={linha.fator} disabled={disabled}
                    onValueChange={v => alterar(i, { fator: v })} placeholder="Ex.: 0,000001…" helperText="Conversão para estoque. Até 6 casas decimais." />
                <Button type="button" color="error" disabled={disabled} aria-label={`Remover componente ${linha.nome}`}
                    onClick={() => onChange((valor ?? []).filter((_, index) => index !== i))}>Remover</Button>
            </Stack>
        </Box>)}
        {vendaAvulsa && !origem && <Typography variant="body2" color="text.secondary">
            Selecione um produto de origem acima ou cadastre um novo produto simples para vinculá-lo agora.
        </Typography>}
        {componenteCarregando && <Typography role="status">Carregando composição…</Typography>}
        {historico.length > 0 && <Box component="details"><Typography component="summary" sx={{ cursor: "pointer" }}>Histórico da composição ({new Set(historico.map(l => l.versao)).size} versões)</Typography>
            {historico.map(l => <Typography key={l.id} variant="body2">v{l.versao} · {l.nome} · {l.quantidade} {l.unidade} × {l.fator} · {formatarDataHora(l.data)} · usuário #{l.usuarioId}</Typography>)}
        </Box>}
    </Stack>;
}
