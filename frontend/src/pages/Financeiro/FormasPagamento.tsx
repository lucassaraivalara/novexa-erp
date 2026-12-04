import { useEffect, useState } from "react";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import { Alert, Button, FormControl, InputLabel, MenuItem, Select, Snackbar } from "@mui/material";
import PageContainer from "../../components/layout/PageContainer";
import PageHeader from "../../components/ui/PageHeader";
import PageFilters from "../../components/ui/PageFilters";
import AppTable, { type AcaoTabela, type Coluna } from "../../components/ui/AppTable";
import StatusChip from "../../components/ui/StatusChip";
import { listarConfiguracoesFormasPagamento, mensagemConfiguracaoFormaPagamento } from "../../services/configuracaoFormaPagamentoService";
import type { ConfiguracaoFormaPagamento } from "../../types/configuracaoFormaPagamento";
import { rotulosTipoFormaPagamento } from "../../types/configuracaoFormaPagamento";
import ConfiguracaoFormaPagamentoForm from "./ConfiguracaoFormaPagamentoForm";
import { podeExecutarAcaoGerencial } from "../../utils/auth/perfis";
import { obterSessao } from "../../utils/auth/sessao";
import { rotulosTipoContaFinanceira } from "../../types/contaFinanceira";

const colunas: Coluna<ConfiguracaoFormaPagamento>[] = [
    { campo: "nomeExibicao", cabecalho: "Nome", largura: 280, prioridade: 0 },
    {
        campo: "tipo",
        cabecalho: "Tipo",
        largura: 160,
        prioridade: 1,
        render: (valor) => rotulosTipoFormaPagamento[valor as keyof typeof rotulosTipoFormaPagamento] ?? valor,
    },
    {
        campo: "contaFinanceiraDestino",
        cabecalho: "Conta destino",
        largura: 220,
        prioridade: 2,
        render: (_valor, linha) => linha.contaFinanceiraDestino ? `${linha.contaFinanceiraDestino.nome} — ${rotulosTipoContaFinanceira[linha.contaFinanceiraDestino.tipo as keyof typeof rotulosTipoContaFinanceira] ?? linha.contaFinanceiraDestino.tipo}`
            : ["DEBITO", "CREDITO"].includes(linha.tipo) ? "Pendente de regularização" : "—",
    },
    {
        campo: "ativo",
        cabecalho: "Situação",
        largura: 120,
        prioridade: 3,
        render: valor => <StatusChip status={valor ? "ATIVA" : "INATIVA"} />,
    },
];

export default function FormasPagamento() {
    const gerencial = podeExecutarAcaoGerencial(obterSessao()?.perfil);
    const [configuracoes, setConfiguracoes] = useState<ConfiguracaoFormaPagamento[]>([]);
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [situacao, setSituacao] = useState<"ativas" | "inativas" | "todas">("ativas");
    const [editor, setEditor] = useState<{ config: ConfiguracaoFormaPagamento | null } | null>(null);
    const [sucesso, setSucesso] = useState(false);

    useEffect(() => {
        const controller = new AbortController();
        listarConfiguracoesFormasPagamento(situacao, controller.signal)
            .then(setConfiguracoes)
            .catch((e) => {
                if (!controller.signal.aborted) setErro(mensagemConfiguracaoFormaPagamento(e, "Não foi possível carregar as configurações de pagamento."));
            })
            .finally(() => {
                if (!controller.signal.aborted) setCarregando(false);
            });
        return () => controller.abort();
    }, [tentativa, situacao]);

    const acoes: AcaoTabela<ConfiguracaoFormaPagamento>[] = gerencial ? [{
        rotulo: "Editar",
        icone: <EditOutlinedIcon fontSize="small" />,
        onClick: (config) => setEditor({ config }),
        tooltip: "Editar configuração de pagamento",
    }] : [];

    function salvo(config: ConfiguracaoFormaPagamento) {
        setConfiguracoes((atuais) => atuais.some((atual) => atual.id === config.id)
            ? atuais.map((atual) => atual.id === config.id ? config : atual)
            : [...atuais, config]);
        setEditor(null);
        setSucesso(true);
    }

    return (
        <PageContainer>
            <PageHeader
                titulo="Formas de pagamento"
                descricao={gerencial ? "Defina como a empresa recebe: nomes, tipos e condições de pagamento." : "Consulte as formas de pagamento disponíveis para a empresa."}
                acaoPrincipal={gerencial ? <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => setEditor({ config: null })}>Nova Configuração</Button> : undefined}
            />

            {erro && (
                <Alert severity="error" action={<Button color="inherit" size="small" onClick={() => { setErro(""); setCarregando(true); setTentativa((valor) => valor + 1); }}>Tentar novamente</Button>}>
                    {erro}
                </Alert>
            )}

            <PageFilters>
                <FormControl size="small" sx={{ minWidth: { xs: "100%", sm: 160 } }}>
                    <InputLabel id="config-pagamento-situacao-label">Situação</InputLabel>
                    <Select labelId="config-pagamento-situacao-label" label="Situação" value={situacao}
                        inputProps={{ "aria-label": "Filtrar configurações por situação", name: "situacao" }}
                        onChange={evento => setSituacao(evento.target.value as "ativas" | "inativas" | "todas")}>
                        <MenuItem value="todas">Todas</MenuItem><MenuItem value="ativas">Ativas</MenuItem><MenuItem value="inativas">Inativas</MenuItem>
                    </Select>
                </FormControl>
            </PageFilters>

            <AppTable
                colunas={colunas}
                linhas={configuracoes}
                carregando={carregando}
                obterChaveLinha={(config) => config.id}
                vazio={{
                    titulo: "Nenhuma configuração encontrada",
                    descricao: erro ? "Listagem indisponível." : situacao !== "todas" ? "Tente ajustar o filtro de situação." : "Não há configurações de pagamento cadastradas.",
                }}
                acoes={acoes}
                minWidth={880}
                stickyActions mobileCards obterAriaLabel={config => `Forma de pagamento: ${config.nomeExibicao}`}
            />

            {gerencial && editor && <ConfiguracaoFormaPagamentoForm config={editor.config} onFechar={() => setEditor(null)} onSalvo={salvo} />}

            <Snackbar open={sucesso} autoHideDuration={5000} onClose={() => setSucesso(false)}>
                <Alert severity="success" onClose={() => setSucesso(false)}>Configuração salva com sucesso.</Alert>
            </Snackbar>
        </PageContainer>
    );
}
