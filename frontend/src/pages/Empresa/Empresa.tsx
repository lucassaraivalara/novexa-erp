import { useEffect, useRef, useState } from "react";
import { Alert, Button, Chip, MenuItem, Snackbar, FormControl, InputLabel, Select } from "@mui/material";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import AssignmentOutlinedIcon from "@mui/icons-material/AssignmentOutlined";
import PageHeader from "../../components/ui/PageHeader";
import PageContainer from "../../components/layout/PageContainer";
import PageFilters from "../../components/ui/PageFilters";
import AppTable, { type Coluna, type AcaoTabela } from "../../components/ui/AppTable";
import { buscarEmpresa, listarEmpresasPaginado, mensagemEmpresa } from "../../services/empresaService";
import type { EmpresaCompleta, EmpresaResumo } from "../../types/empresa";
import EmpresaForm from "./EmpresaForm";
import { regimes } from "./empresaFormulario";
import { formatarDocumentoEmpresa } from "../../utils/validators/documentoEmpresa";

export default function Empresa() {
    const [empresas, setEmpresas] = useState<EmpresaResumo[]>([]);
    const [carregando, setCarregando] = useState(true);
    const [erro, setErro] = useState("");
    const [tentativa, setTentativa] = useState(0);
    const [busca, setBusca] = useState("");
    const [situacao, setSituacao] = useState("ativas");
    const [pagina, setPagina] = useState(0);
    const [porPagina, setPorPagina] = useState(10);
    const [totalItems, setTotalItems] = useState(0);
    const [ordenacao, setOrdenacao] = useState<{ campo: string; direcao: "asc" | "desc" }>({ campo: "razaoSocial", direcao: "asc" });
    const [abrindo, setAbrindo] = useState<number | null>(null);
    const [editor, setEditor] = useState<{ empresa: EmpresaCompleta | null; aba: number } | null>(null);
    const [sucesso, setSucesso] = useState(false);
    const abertura = useRef<AbortController | null>(null);

    useEffect(() => {
        const controller = new AbortController();
        const timer = setTimeout(() => {
            setCarregando(true);
            let ajustandoPagina = false;
            listarEmpresasPaginado({ page: pagina, size: porPagina, sort: `${ordenacao.campo},${ordenacao.direcao}`,
                termo: busca.trim() || undefined, ativo: situacao === "todas" ? undefined : situacao === "ativas" }, controller.signal)
                .then((resposta) => {
                    if (controller.signal.aborted) return;
                    setEmpresas(resposta.items); setTotalItems(resposta.totalItems); setErro("");
                    setPorPagina(resposta.size);
                    if (resposta.page > 0 && !resposta.items.length) {
                        ajustandoPagina = true;
                        setPagina(Math.max(0, resposta.totalPages - 1));
                    } else setPagina(resposta.page);
                })
                .catch((e) => { if (!controller.signal.aborted) setErro(mensagemEmpresa(e, "Não foi possível carregar as empresas.")); })
                .finally(() => { if (!controller.signal.aborted && !ajustandoPagina) setCarregando(false); });
        }, busca.trim() ? 350 : 0);
        return () => { clearTimeout(timer); controller.abort(); };
    }, [tentativa, pagina, porPagina, ordenacao, busca, situacao]);

    useEffect(() => () => abertura.current?.abort(), []);

    async function editar(id: number, aba = 0) {
        abertura.current?.abort();
        const controller = new AbortController();
        abertura.current = controller;
        setAbrindo(id);
        setErro("");
        try {
            const empresa = await buscarEmpresa(id, controller.signal);
            if (!controller.signal.aborted) setEditor({ empresa, aba });
        } catch (e) {
            if (!controller.signal.aborted) setErro(mensagemEmpresa(e, "Não foi possível abrir a empresa."));
        } finally {
            if (!controller.signal.aborted) setAbrindo(null);
        }
    }

    function salvo() {
        setCarregando(true);
        setTentativa((t) => t + 1);
        setEditor(null);
        setSucesso(true);
    }

    const renderFantasia = (valor: unknown): React.ReactNode => String(valor ?? "—");
    const renderCnpj = (valor: unknown): React.ReactNode => <span style={{ whiteSpace: "nowrap", fontVariantNumeric: "tabular-nums" }}>{formatarDocumentoEmpresa(String(valor), String(valor).replace(/\D/g, "").length === 11)}</span>;
    const renderRegime = (_: unknown, linha: EmpresaResumo): React.ReactNode =>
        regimes.find(([v]) => v === linha.cadastro?.regimeTributario)?.[1] ?? "Não informado";
    const renderUf = (valor: unknown): React.ReactNode => String(valor ?? "—");
    const renderAtivo = (valor: unknown): React.ReactNode => <Chip size="small" label={valor ? "Ativa" : "Inativa"} color={valor ? "success" : "default"} variant={valor ? "filled" : "outlined"} />;

    const colunas: Coluna<EmpresaResumo>[] = [
        { campo: "id", cabecalho: "Código", largura: 80, ordenavel: true, prioridade: 5 },
        { campo: "razaoSocial", cabecalho: "Razão Social", largura: 280, ordenavel: true, prioridade: 0 },
        { campo: "nomeFantasia", cabecalho: "Nome Fantasia", largura: 200, render: renderFantasia, prioridade: 1 },
        { campo: "cnpj", cabecalho: "CNPJ / CPF", largura: 160, render: renderCnpj, prioridade: 2 },
        { campo: "cadastro.regimeTributario", cabecalho: "Regime Tributário", largura: 200, render: renderRegime, prioridade: 3 },
        { campo: "cadastro.uf", cabecalho: "UF", largura: 80, render: renderUf, prioridade: 4 },
        { campo: "ativo", cabecalho: "Ativo", largura: 100, render: renderAtivo, prioridade: 4.5 },
    ];

    const acoes: AcaoTabela<EmpresaResumo>[] = [
        {
            rotulo: "Editar",
            icone: <EditOutlinedIcon fontSize="small" />,
            onClick: (e) => editar(e.id),
            desabilitado: () => abrindo !== null,
            tooltip: "Editar empresa",
        },
        {
            rotulo: "Inscrições",
            icone: <AssignmentOutlinedIcon fontSize="small" />,
            onClick: (e) => editar(e.id, 3),
            desabilitado: () => abrindo !== null,
            tooltip: "Inscrições estaduais/municipais",
        },
    ];

    return (
        <PageContainer>
            <PageHeader
                titulo="Empresas"
                descricao="Consulte e mantenha os dados cadastrais e fiscais das empresas."
                acaoPrincipal={<Button variant="contained" startIcon={<AddRoundedIcon />} disabled={abrindo !== null} onClick={() => setEditor({ empresa: null, aba: 0 })}>Nova empresa</Button>}
            />

            {erro && (
                <Alert severity="error" action={<Button color="inherit" onClick={() => { setErro(""); setCarregando(true); setTentativa((t) => t + 1); }}>Tentar novamente</Button>}>
                    {erro}
                </Alert>
            )}

            <PageFilters busca={{ placeholder: "Buscar por Razão Social ou CNPJ / CPF", valor: busca,
                onChange: valor => { setBusca(valor); setPagina(0); }, carregando }}>
                <FormControl size="small" sx={{ minWidth: { xs: "100%", sm: 160 } }}>
                    <InputLabel id="empresa-situacao-label">Situação</InputLabel>
                    <Select labelId="empresa-situacao-label" label="Situação" value={situacao}
                        inputProps={{ "aria-label": "Filtrar empresas por situação" }}
                        onChange={e => { setSituacao(e.target.value); setPagina(0); }}>
                        <MenuItem value="todas">Todas</MenuItem><MenuItem value="ativas">Ativas</MenuItem><MenuItem value="inativos">Inativas</MenuItem>
                    </Select>
                </FormControl>
            </PageFilters>

            <AppTable
                colunas={colunas}
                linhas={empresas}
                carregando={carregando}
                obterChaveLinha={(e) => e.id}
                vazio={{
                    titulo: "Nenhuma empresa encontrada",
                    descricao: erro ? "Listagem indisponível." : "Cadastre uma nova empresa para começar.",
                }}
                acoes={acoes}
                ordenacaoRemota
                ordenacao={{ campo: ordenacao.campo, direcao: ordenacao.direcao, onSort: (campo) => {
                    setPagina(0);
                    setOrdenacao((atual) => ({ campo, direcao: atual.campo === campo && atual.direcao === "asc" ? "desc" : "asc" }));
                } }}
                paginacao={{
                    pagina,
                    linhasPorPagina: porPagina,
                    total: totalItems,
                    onPageChange: setPagina,
                    onRowsPerPageChange: (linhas: number) => { setPorPagina(linhas); setPagina(0); },
                    opcoesLinhasPorPagina: [10, 25, 50],
                }}
                minWidth={1000}
                stickyActions mobileCards obterAriaLabel={empresa => `Empresa: ${empresa.razaoSocial}`}
            />

            {editor && <EmpresaForm empresa={editor.empresa} abaInicial={editor.aba} onFechar={() => setEditor(null)} onSalvo={salvo} />}

            <Snackbar open={sucesso} autoHideDuration={5000} onClose={() => setSucesso(false)}>
                <Alert severity="success" onClose={() => setSucesso(false)}>Empresa salva com sucesso.</Alert>
            </Snackbar>
        </PageContainer>
    );
}
