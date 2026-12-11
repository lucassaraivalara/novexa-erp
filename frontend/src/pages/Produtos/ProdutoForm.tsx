import ComposicaoProdutoCampos from "./ComposicaoProdutoCampos";
import CampoTexto from "../../components/ui/CampoTexto";
import { consumoPorEquivalencia, prepararComposicao, unidadeUn, type FinalidadeComposicao, type LinhaComposicao } from "./composicaoProduto";
import ClassificacaoProdutoCampos from "./ClassificacaoProdutoCampos";
import { type ClassificacaoProduto } from "./classificacaoProdutoUtils";
import {useEffect, useRef, useState, type ChangeEvent, type FormEvent, type ReactNode} from "react";
import api from "../../services/api";
import {
    Alert,
    Button,
    Box,
    CircularProgress,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    Divider,
    FormControlLabel,
    IconButton,
    Radio,
    RadioGroup,
    Stack,
    Switch,
    Tab,
    Tabs,
    TextField,
    Typography,
} from "@mui/material";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import DeleteOutlineRoundedIcon from "@mui/icons-material/DeleteOutlineRounded";
import HistoryRoundedIcon from "@mui/icons-material/HistoryRounded";
import { formatarDataHora } from "../../utils/dataHora";
import HistoricoPrecoProdutoDrawer from "./HistoricoPrecoProdutoDrawer";
import TuneRoundedIcon from "@mui/icons-material/TuneRounded";
import CadastroDialog from "../../components/ui/CadastroDialog";
import { CampoMonetario, CampoQuantidade } from "../../components/ui/CampoDecimal";
import { numeroDecimal } from "../../utils/numeroFormulario";
import { obterEmpresaAtiva } from "../../utils/auth/sessao";
import type {ContextoConversaoKit, Produto, ProdutoFornecedorVinculoInput, ProdutoInput} from "../../types/produto";
import {
    buscarProdutoPorId, cadastrarProduto, consultarContextoConversaoKit, consultarHistoricoPrecos, lerImagemParaPreview, listarKitsDependentes, obterMensagemDaApi,
    validarArquivoImagem, type KitDependente
} from "../../services/produtoService";
import { obterEstadoEstoque, obterMensagemEstoque, type MovimentacaoEstoque } from "../../services/estoqueService";
import { impedimentoMovimentacao, saldoFisicoOperacional } from "../Estoque/estoqueRegras";
import AjusteSaldoProdutoDialog from "./AjusteSaldoProdutoDialog";
import FornecedorAutocomplete, { type FornecedorOpcao } from "../../components/fornecedores/FornecedorAutocomplete";
import FornecedorForm from "../../components/fornecedores/FornecedorForm";
import ProdutoGaleria from "./ProdutoGaleria";

type ProdutoFormProps = {
    aberto: boolean;
    onFechar: () => void;
} & ({
    modo?: "completo";
    produto: Produto | null;
    duplicando?: boolean;
    carregandoProduto: boolean;
    salvando: boolean;
    erroExterno: string;
    onSalvar: (dados: ProdutoInput, arquivoImagem: File | null, removerImagem: boolean) => Promise<void>;
    dadosIniciais?: never;
    onSalvo?: never;
} | {
    modo: "rapido";
    duplicando?: never;
    dadosIniciais?: Partial<Pick<ProdutoInput, "nome" | "codigoBarras" | "unidadeMedida" | "precoCusto">>;
    onSalvo: (produto: Produto) => void;
    produto?: never;
    carregandoProduto?: never;
    salvando?: never;
    erroExterno?: never;
    onSalvar?: never;
});

type EstadoFormulario = {
    codigoInterno: string;
    codigoBarras: string;
    ncm: string;
    cest: string;
    nome: string;
    descricao: string;
    unidadeMedida: string;
    precoCusto: string;
    precoVenda: string;
    estoqueMinimo: string;
    estoqueInicial: string;
    controlaEstoque: boolean;
    ativo: boolean;
};

type LinhaVinculo = {
    fornecedor: FornecedorOpcao | null;
    codigoReferencia: string;
    /** 1 embalagem comprada = X unidades do produto. Vazio = sem conversão (1:1). */
    fatorConversao: string;
};

// Abas do cadastro completo, por responsabilidade: padrão reutilizável para futuros cadastros.
const ABAS = ["Dados gerais", "Preços e estoque", "Fornecedores", "Composição", "Fiscal"] as const;

function PainelAbaProduto({ indice, ativo, semAbas = false, children }: {
    indice: number; ativo: boolean; semAbas?: boolean; children: ReactNode;
}) {
    if (semAbas) return ativo ? <>{children}</> : null;
    return <Box role="tabpanel" id={`produto-painel-${indice}`} aria-labelledby={`produto-aba-${indice}`}
        hidden={!ativo} tabIndex={ativo ? 0 : -1} sx={{ minWidth: 0, outline: "none" }}>
        {ativo ? children : null}
    </Box>;
}

const estadoInicial: EstadoFormulario = {
    codigoInterno: "",
    codigoBarras: "",
    ncm: "",
    cest: "",
    nome: "",
    descricao: "",
    unidadeMedida: "UN",
    precoCusto: "0,00",
    precoVenda: "",
    estoqueMinimo: "0,000",
    estoqueInicial: "",
    controlaEstoque: true,
    ativo: true,
};

function criarEstadoFormulario(produto: Produto | null, duplicando = false): EstadoFormulario {
    if (!produto) return estadoInicial;

    return {
        codigoInterno: duplicando ? "" : produto.codigoInterno ?? "",
        codigoBarras: duplicando ? "" : produto.codigoBarras ?? "",
        ncm: produto.ncm ?? "",
        cest: produto.cest ?? "",
        nome: produto.nome,
        descricao: produto.descricao ?? "",
        unidadeMedida: produto.unidadeMedida ?? "UN",
        precoCusto: numeroParaCampo(duplicando && produto.composto ? 0 : produto.precoCusto, 2),
        precoVenda: numeroParaCampo(produto.precoVenda, 2),
        estoqueMinimo: numeroParaCampo(produto.estoqueMinimo, 3),
        estoqueInicial: "",
        controlaEstoque: produto.controlaEstoque,
        ativo: duplicando ? true : produto.ativo,
    };
}

function numeroParaCampo(valor: number, casas: number): string {
    return Number(valor).toFixed(casas).replace(".", ",");
}

function campoParaNumero(
    valor: string,
    maximoCasasDecimais: number,
    moeda = false
): number | null {
    return numeroDecimal(valor, maximoCasasDecimais, moeda);
}

function ProdutoForm({
                         aberto,
                         modo = "completo",
                         produto = null,
                         duplicando = false,
                         carregandoProduto = false,
                         salvando: salvandoExterno = false,
                         erroExterno = "",
                         dadosIniciais,
                         onFechar,
                         onSalvar,
                         onSalvo,
                     }: ProdutoFormProps) {
    const rapido = modo === "rapido";
    const [suportaKit, setSuportaKit] = useState(false);
    useEffect(() => {
        if (rapido) return;
        const c=new AbortController();
        api.get<{habilitado:boolean}>("/produtos/composicao/capacidade",{signal:c.signal})
            .then(r=>{if(!c.signal.aborted)setSuportaKit(r.data.habilitado===true);}).catch(()=>{});
        return ()=>c.abort();
    },[rapido]);
    const [composto, setComposto] = useState(!!produto?.composto && !duplicando);
    const [componentes, setComponentes] = useState<LinhaComposicao[] | null>(produto?.composto && !duplicando ? null : []);
    const [finalidadeComposicao, setFinalidadeComposicao] = useState<FinalidadeComposicao>("kit");
    const [equivalenciaAvulsa, setEquivalenciaAvulsa] = useState("");
    const [cadastroComponenteAberto, setCadastroComponenteAberto] = useState(false);
    const [formulario, setFormulario] = useState<EstadoFormulario>(() =>
        rapido ? {
            ...estadoInicial,
            nome: dadosIniciais?.nome ?? "",
            codigoBarras: dadosIniciais?.codigoBarras ?? "",
            unidadeMedida: dadosIniciais?.unidadeMedida ?? "UN",
            precoCusto: String(dadosIniciais?.precoCusto ?? 0).replace(".", ","),
        } : criarEstadoFormulario(produto, duplicando)
    );
    const [codigoAutomatico, setCodigoAutomatico] = useState(duplicando);
    const [salvandoRapido, setSalvandoRapido] = useState(false);
    const [fornecedor, setFornecedor] = useState<FornecedorOpcao | null>(produto?.fornecedor ?? null);
    const [cadastroFornecedorContextual, setCadastroFornecedorContextual] = useState<{ tipo: "principal" } | { tipo: "adicional"; indice: number } | null>(null);
    const [classificacao, setClassificacao] = useState<ClassificacaoProduto>({ categoria: produto?.categoria ?? null, subcategoria: produto?.subcategoria ?? null, marca: produto?.marca ?? null });
    const [erroRapido, setErroRapido] = useState("");
    const [abaAtual, setAbaAtual] = useState(0);
    const [campoFocoPendente, setCampoFocoPendente] = useState("");
    // Duplicação não copia os vínculos adicionais: o código de referência é específico do vínculo original.
    const [vinculos, setVinculos] = useState<LinhaVinculo[]>(() =>
        !rapido && !duplicando
            ? (produto?.fornecedoresAdicionais ?? []).map((v) => ({
                fornecedor: v.fornecedor,
                codigoReferencia: v.codigoReferencia ?? "",
                fatorConversao: v.fatorConversao != null ? String(v.fatorConversao) : "",
            }))
            : []
    );
    const [erroVinculos, setErroVinculos] = useState("");
    const [produtoParaAjuste, setProdutoParaAjuste] = useState<Produto | null>(null);
    const [ultimaMovimentacaoEsperada, setUltimaMovimentacaoEsperada] = useState(0);
    const [preparandoAjuste, setPreparandoAjuste] = useState(false);
    const [erroPrepararAjuste, setErroPrepararAjuste] = useState("");
    const [saldoAjustado, setSaldoAjustado] = useState<{ produtoId: number; saldo: number } | null>(null);
    const [sucessoAjuste, setSucessoAjuste] = useState("");
    const ocupado = useRef(false);

    useEffect(() => {
        if (!campoFocoPendente || rapido) return;
        const frame = window.requestAnimationFrame(() => {
            document.querySelector<HTMLElement>(campoFocoPendente)?.focus();
            setCampoFocoPendente("");
        });
        return () => window.cancelAnimationFrame(frame);
    }, [abaAtual, campoFocoPendente, rapido]);

    function navegarParaErro(indice: number, seletor: string) {
        setAbaAtual(indice);
        setCampoFocoPendente(seletor);
    }
    const salvando = salvandoExterno || salvandoRapido;
    const mensagemErro = erroExterno || erroRapido;
    const editando = produto !== null && !duplicando;
    const empresaControlaEstoque = obterEmpresaAtiva()?.controlaEstoque !== false;
    const mostrarEstoqueInicial = !rapido && !editando && empresaControlaEstoque
        && formulario.controlaEstoque && !composto;
    const editandoKit = editando && Boolean(produto?.composto);
    const convertendoParaKit = editando && !produto?.composto && composto;
    const unidadeAlterada = Boolean(produto && !carregandoProduto && formulario.unidadeMedida.trim().toUpperCase() !== (produto.unidadeMedida ?? "UN").trim().toUpperCase());
    const configuracaoEstoqueAlterada = Boolean(produto && (formulario.ativo !== produto.ativo || formulario.controlaEstoque !== produto.controlaEstoque || composto !== Boolean(produto.composto) || unidadeAlterada));
    const impedimentoAjuste = produto
        ? configuracaoEstoqueAlterada
            ? "Salve as alterações de situação, controle, tipo ou unidade antes de ajustar o saldo."
            : produto.composto && !produto.controlaEstoque
                ? "Kit/Combo sem controle de estoque. Reative o controle antes de regularizar o saldo residual."
                : impedimentoMovimentacao(produto, "AJUSTE")
        : "Salve o produto antes de ajustar o saldo.";
    const saldoFisicoExibido = produto && saldoAjustado?.produtoId === produto.id
        ? saldoAjustado.saldo
        : produto ? saldoFisicoOperacional(produto) : 0;

    const contextoSaldo = `${produto?.id}:${produto?.estoqueAtual}:${produto?.saldoFisico}`;
    const [contextoSaldoAnterior, setContextoSaldoAnterior] = useState(contextoSaldo);
    if (contextoSaldoAnterior !== contextoSaldo) {
        setContextoSaldoAnterior(contextoSaldo);
        setSaldoAjustado(null);
        setSucessoAjuste("");
    }

    async function abrirAjusteSaldo() {
        if (!produto || !editando || carregandoProduto || salvando || preparandoAjuste) return;
        setErroPrepararAjuste("");
        if (configuracaoEstoqueAlterada) {
            setErroPrepararAjuste("Salve primeiro as alterações de situação, controle, tipo ou unidade do produto. Os demais dados não serão perdidos.");
            return;
        }
        setPreparandoAjuste(true);
        try {
            const atualizado = await buscarProdutoPorId(produto.id);
            const contextoDivergente = atualizado.empresaId !== produto.empresaId
                || Boolean(atualizado.composto) !== Boolean(produto.composto)
                || atualizado.ativo !== produto.ativo
                || atualizado.controlaEstoque !== produto.controlaEstoque
                || (atualizado.unidadeMedida ?? "UN").trim().toUpperCase() !== (produto.unidadeMedida ?? "UN").trim().toUpperCase();
            if (contextoDivergente) {
                setErroPrepararAjuste("A situação, o controle, o tipo ou a unidade deste produto mudou desde a abertura. Recarregue o cadastro antes de ajustar; suas alterações atuais foram preservadas.");
                return;
            }
            const impedimento = atualizado.composto && !atualizado.controlaEstoque
                ? "Kit/Combo sem controle de estoque. Reative o controle antes de regularizar o saldo residual."
                : impedimentoMovimentacao(atualizado, "AJUSTE");
            if (impedimento) {
                setErroPrepararAjuste(impedimento);
                return;
            }
            const estado = await obterEstadoEstoque(produto.id);
            setUltimaMovimentacaoEsperada(estado.ultimaMovimentacaoId);
            setProdutoParaAjuste(atualizado.composto
                ? { ...atualizado, saldoFisico: estado.saldoAtual }
                : { ...atualizado, estoqueAtual: estado.saldoAtual });
        } catch (e) {
            setErroPrepararAjuste(obterMensagemEstoque(e, "Não foi possível atualizar o saldo. Tente novamente."));
        } finally {
            setPreparandoAjuste(false);
        }
    }

    function registrarSaldoAjustado(movimentacao: MovimentacaoEstoque) {
        setSaldoAjustado({ produtoId: movimentacao.produtoId, saldo: movimentacao.saldoPosterior });
        setSucessoAjuste("Saldo de estoque ajustado com sucesso.");
        setProdutoParaAjuste(null);
    }
    const [historicoPrecoAberto, setHistoricoPrecoAberto] = useState(false);
    const [ultimaAlteracaoPreco, setUltimaAlteracaoPreco] = useState<string | null>(null);

    const produtoHistoricoId = produto?.id;
    const contextoHistorico = `${aberto}:${rapido}:${editando}:${produtoHistoricoId}`;
    const [contextoHistoricoAnterior, setContextoHistoricoAnterior] = useState(contextoHistorico);
    if (contextoHistoricoAnterior !== contextoHistorico) {
        setContextoHistoricoAnterior(contextoHistorico);
        setHistoricoPrecoAberto(false);
        setUltimaAlteracaoPreco(null);
    }

    useEffect(() => {
        if (!aberto || rapido || !editando || produtoHistoricoId == null) return;
        const controle = new AbortController();
        consultarHistoricoPrecos(produtoHistoricoId, "TODOS", 0, 1, controle.signal)
            .then(resposta => {
                if (!controle.signal.aborted) setUltimaAlteracaoPreco(resposta.ultimaAlteracaoEm);
            })
            .catch(() => {
                if (!controle.signal.aborted) setUltimaAlteracaoPreco(null);
            });
        return () => controle.abort();
    }, [aberto, rapido, editando, produtoHistoricoId]);

    // Kits/Combos cuja composição vigente usa este produto como componente.
    const [kitsDependentes, setKitsDependentes] = useState<KitDependente[] | null>(null);
    const [contextoConversao, setContextoConversao] = useState<ContextoConversaoKit | null>(null);
    const [carregandoContextoConversao, setCarregandoContextoConversao] = useState(false);
    const [erroContextoConversao, setErroContextoConversao] = useState("");
    const [tentativaContextoConversao, setTentativaContextoConversao] = useState(0);
    // Alteração crítica aguardando confirmação do operador.
    const [pendencia, setPendencia] = useState<null | { campo: "controlaEstoque" | "ativo"; valor: boolean }>(null);
    const [confirmacaoConversao, setConfirmacaoConversao] = useState<ProdutoInput | null>(null);

    useEffect(() => {
        if (!aberto || rapido || !editando || !produto) return;
        const controle = new AbortController();
        listarKitsDependentes(produto.id, controle.signal)
            .then((lista) => { if (!controle.signal.aborted) setKitsDependentes(lista); })
            .catch(() => { if (!controle.signal.aborted) setKitsDependentes([]); });
        return () => controle.abort();
    }, [aberto, rapido, editando, produto]);

    useEffect(() => {
        if (!aberto || rapido || !convertendoParaKit || !produto) return;
        const controle = new AbortController();
        const timer = setTimeout(() => {
            setCarregandoContextoConversao(true);
            setErroContextoConversao("");
            consultarContextoConversaoKit(produto.id, controle.signal)
                .then((dados) => { if (!controle.signal.aborted) setContextoConversao(dados); })
                .catch((e) => {
                    if (!controle.signal.aborted) {
                        setContextoConversao(null);
                        setErroContextoConversao(obterMensagemDaApi(e, "Não foi possível analisar o contexto atual do produto."));
                    }
                })
                .finally(() => { if (!controle.signal.aborted) setCarregandoContextoConversao(false); });
        }, 0);
        return () => { clearTimeout(timer); controle.abort(); };
    }, [aberto, rapido, convertendoParaKit, produto, tentativaContextoConversao]);

    const kitsDependentesConversao = contextoConversao?.kitsDependentes ?? kitsDependentes ?? [];
    const bloqueadoPorKitAninhado = convertendoParaKit && kitsDependentesConversao.length > 0;
    const consequenciasConversao = (() => {
        if (!convertendoParaKit || !produto) return [];
        const itens: string[] = [];
        const saldoResidual = contextoConversao?.saldoFisicoAtual ?? produto.saldoFisico ?? produto.estoqueAtual ?? 0;
        const unidade = contextoConversao?.unidadeMedida ?? produto.unidadeMedida;
        const custoAtual = contextoConversao?.precoCustoAtual ?? produto.precoCusto;
        const controlaAtual = contextoConversao?.controlaEstoqueAtual ?? produto.controlaEstoque;
        const qtdBr = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 3 });
        const moedaBr = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
        if (saldoResidual !== 0) {
            itens.push(`O saldo físico residual de ${qtdBr.format(saldoResidual)} ${unidade} será preservado separadamente (não será zerado nem somado ao Kit/Combo) e poderá ser regularizado em Estoque → Saldo.`);
        }
        if (contextoConversao?.possuiVendasAnteriores || contextoConversao?.possuiMovimentacoesAnteriores) {
            itens.push("Vendas, movimentações e entradas anteriores continuarão com suas regras originais (inclusive cancelamentos e devoluções).");
        }
        if (custoAtual > 0) {
            itens.push(`O preço de custo cadastral (${moedaBr.format(custoAtual)}) passará a ser calculado automaticamente pela soma dos componentes.`);
        }
        if (!controlaAtual) {
            itens.push("O controle de estoque será ativado automaticamente (obrigatório para Kit/Combo), com disponibilidade calculada pelos componentes.");
        }
        if (contextoConversao?.publicadoLojaVirtual) {
            itens.push("O produto está publicado na Loja Virtual e será despublicado automaticamente ao salvar, pois Kits/Combos são inelegíveis na loja.");
        }
        if (contextoConversao?.possuiEntradasRascunho) {
            itens.push(`Existem ${contextoConversao.quantidadeEntradasRascunho} entrada(s) de mercadoria em rascunho com este produto; elas não poderão ser confirmadas após a conversão.`);
        }
        if (contextoConversao?.possuiVendasAbertas) {
            itens.push(`Existem ${contextoConversao.quantidadeVendasAbertas} venda(s) em aberto com este produto; após salvar, remova e reinclua o item nessas vendas.`);
        }
        return itens;
    })();

    const [erros, setErros] = useState<
        Partial<Record<keyof EstadoFormulario, string>>
    >({});

    const [arquivoImagem, setArquivoImagem] = useState<File | null>(null);
    const [previewImagem, setPreviewImagem] = useState<string | null>(duplicando ? null : produto?.imagemUrl ?? null);
    const [imagemRemovida, setImagemRemovida] = useState(false);
    const [lendoImagem, setLendoImagem] = useState(false);
    const [erroImagem, setErroImagem] = useState("");
    const leituraImagemAtual = useRef(0);

    useEffect(() => () => {
        leituraImagemAtual.current += 1;
    }, []);

    function alterarCampo<K extends keyof EstadoFormulario>(
        campo: K,
        valor: EstadoFormulario[K]
    ) {
        setFormulario((atual) => ({
            ...atual,
            [campo]: valor,
        }));

        setErros((atual) => ({
            ...atual,
            [campo]: undefined,
        }));
    }

    function confirmarPendencia() {
        if (pendencia) alterarCampo(pendencia.campo, pendencia.valor);
        setPendencia(null);
    }

    function alterarControlaEstoque(ligado: boolean) {
        if (!ligado && editando && !rapido && formulario.controlaEstoque) {
            setPendencia({ campo: "controlaEstoque", valor: false });
            return;
        }
        alterarCampo("controlaEstoque", ligado);
    }

    function alterarAtivo(ligado: boolean) {
        if (!ligado && editando && !rapido && formulario.ativo) {
            setPendencia({ campo: "ativo", valor: false });
            return;
        }
        alterarCampo("ativo", ligado);
    }

    function selecionarImagem(evento: ChangeEvent<HTMLInputElement>) {
        const input = evento.currentTarget;
        const arquivo = input.files?.[0];
        input.value = "";

        if (!arquivo) {
            return;
        }

        const leituraId = ++leituraImagemAtual.current;
        setLendoImagem(false);
        setArquivoImagem(null);
        setImagemRemovida(false);
        setPreviewImagem(duplicando ? null : produto?.imagemUrl ?? null);
        setErroImagem("");
        const erroValidacao = validarArquivoImagem(arquivo);
        if (erroValidacao) {
            setErroImagem(erroValidacao);
            return;
        }

        setArquivoImagem(arquivo);
        setLendoImagem(true);
        void lerImagemParaPreview(arquivo)
            .then(preview => {
                if (leituraImagemAtual.current === leituraId) setPreviewImagem(preview);
            })
            .catch((erro: unknown) => {
                if (leituraImagemAtual.current !== leituraId) return;
                setArquivoImagem(null);
                setPreviewImagem(duplicando ? null : produto?.imagemUrl ?? null);
                setErroImagem(erro instanceof Error ? erro.message : "Não foi possível carregar a pré-visualização da imagem.");
            })
            .finally(() => {
                if (leituraImagemAtual.current === leituraId) setLendoImagem(false);
            });
    }

    function removerImagem() {
        leituraImagemAtual.current += 1;
        setLendoImagem(false);
        setErroImagem("");
        setArquivoImagem(null);
        setPreviewImagem(null);
        setImagemRemovida(true);
    }

    function atualizarVinculo(indice: number, parte: Partial<LinhaVinculo>) {
        setVinculos((atual) => atual.map((linha, i) => (i === indice ? { ...linha, ...parte } : linha)));
        setErroVinculos("");
    }

    function adicionarVinculo() {
        setVinculos((atual) => [...atual, { fornecedor: null, codigoReferencia: "", fatorConversao: "" }]);
    }

    function removerVinculo(indice: number) {
        setVinculos((atual) => atual.filter((_, i) => i !== indice));
        setErroVinculos("");
    }

    function validar(): ProdutoInput | null {
        const novosErros: Partial<
            Record<keyof EstadoFormulario, string>
        > = {};

        const precoCusto = campoParaNumero(formulario.precoCusto, 2, true);
        const precoVenda = campoParaNumero(formulario.precoVenda, 2, true);
        const estoqueMinimo = campoParaNumero(
            formulario.estoqueMinimo,
            3
        );
        const estoqueInicialInformado = formulario.estoqueInicial.trim() !== "";
        const estoqueInicial = estoqueInicialInformado
            ? campoParaNumero(formulario.estoqueInicial, 3)
            : null;

        if (!formulario.nome.trim()) {
            novosErros.nome = "Informe o nome do produto.";
        }

        if (formulario.nome.trim().length > 150) {
            novosErros.nome = "Use no máximo 150 caracteres.";
        }

        if (!formulario.unidadeMedida.trim()) {
            novosErros.unidadeMedida = "Informe a unidade de medida.";
        }

        if (formulario.unidadeMedida.trim().length > 10) {
            novosErros.unidadeMedida = "Use no máximo 10 caracteres.";
        }

        if (formulario.codigoInterno.length > 60) {
            novosErros.codigoInterno = "Use no máximo 60 caracteres.";
        }
        if (duplicando && !codigoAutomatico && !formulario.codigoInterno.trim()) {
            novosErros.codigoInterno = "Informe um código interno válido.";
        }
        if (formulario.codigoInterno.trim() && !/[\p{L}\p{N}]/u.test(formulario.codigoInterno)) {
            novosErros.codigoInterno = "Informe um código interno válido.";
        }

        if (formulario.codigoBarras.length > 60) {
            novosErros.codigoBarras = "Use no máximo 60 caracteres.";
        }
        if (formulario.ncm && !/^\d{8}$/.test(formulario.ncm)) novosErros.ncm = "NCM deve conter 8 dígitos.";
        if (formulario.cest && !/^\d{7}$/.test(formulario.cest)) novosErros.cest = "CEST deve conter 7 dígitos.";

        if (formulario.descricao.length > 2000) {
            novosErros.descricao = "Use no máximo 2000 caracteres.";
        }

        if (precoCusto === null) {
            novosErros.precoCusto =
                "Use um valor não negativo com até 2 casas decimais.";
        }

        if (precoVenda === null) {
            novosErros.precoVenda =
                "Use um valor não negativo com até 2 casas decimais.";
        }

        if (
            formulario.controlaEstoque &&
            estoqueMinimo === null
        ) {
            novosErros.estoqueMinimo =
                "Use uma quantidade não negativa com até 3 casas decimais.";
        }
        if (mostrarEstoqueInicial && estoqueInicialInformado
                && (estoqueInicial === null || estoqueInicial < 0)) {
            novosErros.estoqueInicial = "Use uma quantidade não negativa com até 3 casas decimais.";
        }

        setErros(novosErros);

        if (
            Object.keys(novosErros).length > 0 ||
            precoCusto === null ||
            precoVenda === null ||
            (formulario.controlaEstoque &&
                estoqueMinimo === null)
        ) {
            if (!rapido) {
                const primeiroCampo = Object.keys(novosErros)[0];
                const indice = primeiroCampo === "ncm" || primeiroCampo === "cest" ? 4
                    : (["unidadeMedida", "precoCusto", "precoVenda", "estoqueMinimo"] as string[]).includes(primeiroCampo) ? 1 : 0;
                if (primeiroCampo) navegarParaErro(indice, `[name="${primeiroCampo}"]`);
            }
            return null;
        }

        if (bloqueadoPorKitAninhado) {
            if (!rapido) navegarParaErro(3, "#produto-painel-3");
            setErroRapido(`Este produto é componente de outro(s) Kit/Combo(s) (${kitsDependentesConversao.map(k => k.nome).join(", ")}). Remova-o dessas composições antes de convertê-lo.`);
            return null;
        }

        let composicao;
        let linhasParaComposicao = componentes;
        if (composto && finalidadeComposicao === "avulsa") {
            if (!unidadeUn(formulario.unidadeMedida)) {
                setErroRapido("Para vender unidades avulsas, defina a unidade deste produto como UN.");
                navegarParaErro(1, '[name="unidadeMedida"]');
                return null;
            }
            if (componentes === null) {
                setErroRapido("Aguarde a composição atual carregar antes de salvar.");
                navegarParaErro(3, "#produto-painel-3");
                return null;
            }
            if (componentes.length !== 1 || !unidadeUn(componentes[0]?.unidadeEstoque ?? "")) {
                setErroRapido("Selecione um único produto de origem com unidade UN e controle de estoque.");
                navegarParaErro(3, '[name="buscaComponente"]');
                return null;
            }
            const quantidadeExata = consumoPorEquivalencia(equivalenciaAvulsa);
            if (!quantidadeExata) {
                setErroRapido("Informe uma equivalência que resulte em consumo exato na precisão atual de 3 casas decimais, como 10 ou 20 unidades.");
                navegarParaErro(3, '[name="equivalenciaUnidadesDerivadas"]');
                return null;
            }
            linhasParaComposicao = [{ ...componentes[0], quantidade: quantidadeExata, unidade: "UN", fator: "1" }];
        }
        try { if (composto && linhasParaComposicao !== null) composicao=prepararComposicao(linhasParaComposicao); }
        catch (e) {
            if (!rapido) navegarParaErro(3, finalidadeComposicao === "avulsa" ? '[name="equivalenciaUnidadesDerivadas"]' : componentes?.length ? '[name="quantidadeComponente0"]' : '[name="buscaComponente"]');
            setErroRapido(e instanceof Error ? e.message : "Composicao invalida.");
            return null;
        }
        setErroRapido("");

        const vinculosValidos: ProdutoFornecedorVinculoInput[] = [];
        if (!rapido) {
            const vistos = new Set<number>();
            for (const linha of vinculos) {
                if (!linha.fornecedor) {
                    setErroVinculos("Informe o fornecedor de cada vínculo adicional ou remova a linha.");
                    navegarParaErro(2, `[name="fornecedorAdicional${vinculos.indexOf(linha)}"]`);
                    return null;
                }
                if (vistos.has(linha.fornecedor.id)) {
                    setErroVinculos("O mesmo fornecedor aparece mais de uma vez nos vínculos adicionais.");
                    navegarParaErro(2, `[name="fornecedorAdicional${vinculos.indexOf(linha)}"]`);
                    return null;
                }
                vistos.add(linha.fornecedor.id);
                if (linha.codigoReferencia.length > 60) {
                    setErroVinculos("Use no máximo 60 caracteres no código de referência.");
                    navegarParaErro(2, `[name="codigoReferencia${vinculos.indexOf(linha)}"]`);
                    return null;
                }
                const fator = linha.fatorConversao.trim();
                const fatorNumerico = fator ? numeroDecimal(fator, 3) : null;
                if (fator && (!/^\d+(?:[.,]\d{1,3})?$/.test(fator) || fatorNumerico === null || fatorNumerico <= 0)) {
                    setErroVinculos("Informe um fator de conversão maior que zero (ex.: 20 para 1 maço = 20 unidades).");
                    navegarParaErro(2, `[name="fatorConversao${vinculos.indexOf(linha)}"]`);
                    return null;
                }
                vinculosValidos.push({
                    fornecedorId: linha.fornecedor.id,
                    codigoReferencia: linha.codigoReferencia.trim() || null,
                    fatorConversao: fatorNumerico,
                });
            }
            setErroVinculos("");
        }

        return {
            ...(!rapido ? { composto, ...(composicao ? { componentes: composicao } : {}) } : {}),
            ...(!rapido ? { fornecedorId: fornecedor?.id ?? null, categoriaId: classificacao.categoria?.id ?? null, subcategoriaId: classificacao.subcategoria?.id ?? null, marcaId: classificacao.marca?.id ?? null } : {}),
            ...(!rapido ? { fornecedoresAdicionais: vinculosValidos } : {}),
            codigoInterno: duplicando && codigoAutomatico ? null : formulario.codigoInterno.trim() || null,
            codigoBarras:
                formulario.codigoBarras.trim() || null,
            ...(!rapido ? { ncm: formulario.ncm.trim() || null, cest: formulario.cest.trim() || null } : {}),
            nome: formulario.nome.trim(),
            descricao: formulario.descricao.trim() || null,
            unidadeMedida: formulario.unidadeMedida.trim(),
            precoCusto,
            precoVenda,
            ...(mostrarEstoqueInicial && estoqueInicialInformado ? { estoqueInicial: estoqueInicial! } : {}),
            estoqueMinimo: formulario.controlaEstoque
                ? estoqueMinimo!
                : 0,
            controlaEstoque: formulario.controlaEstoque,
            ativo: formulario.ativo,
        };
    }

    async function concluirEnvio(dados: ProdutoInput) {
        if (!rapido) {
            if (ocupado.current) return;
            ocupado.current = true;
            try { await onSalvar?.(dados, arquivoImagem, imagemRemovida); }
            finally { ocupado.current = false; }
            return;
        }
        ocupado.current = true; setSalvandoRapido(true); setErroRapido("");
        try { onSalvo?.(await cadastrarProduto(dados)); }
        catch (e) { setErroRapido(obterMensagemDaApi(e, "Não foi possível cadastrar o produto.")); }
        finally { ocupado.current = false; setSalvandoRapido(false); }
    }

    async function enviar(
        evento: FormEvent<HTMLFormElement>
    ) {
        evento.preventDefault();

        if (salvando || carregandoProduto || lendoImagem || erroImagem || ocupado.current) return;

        const dados = validar();

        if (dados) {
            if (!rapido && convertendoParaKit && consequenciasConversao.length > 0) {
                setConfirmacaoConversao(dados);
                return;
            }
            await concluirEnvio(dados);
        }
    }

    return (
        <>
        <CadastroDialog
            aberto={aberto}
            variante={rapido ? "compact" : "full"}
            titulo={duplicando ? "Duplicar produto" : editando ? "Editar produto" : "Novo produto"}
            descricao={
                rapido ? "Cadastro rápido: só o essencial." : duplicando
                    ? `Novo produto baseado em “${produto?.nome ?? "produto"}”. Revise os dados antes de criar.` : editando
                    ? "Revise os dados e salve as alterações."
                    : "Preencha os dados para cadastrar um produto."
            }
            salvando={salvando}
            desabilitarSalvar={carregandoProduto || lendoImagem || Boolean(erroImagem)}
            textoSalvar={
                rapido ? "Cadastrar e selecionar" : duplicando ? "Criar produto" : editando
                    ? "Salvar alterações"
                    : "Cadastrar produto"
            }
            onFechar={onFechar}
            onSubmit={enviar}
            navegacao={rapido ? undefined : (
                <Tabs
                    value={abaAtual}
                    onChange={(_, valor) => setAbaAtual(valor)}
                    variant="scrollable"
                    scrollButtons="auto"
                    aria-label="Seções do cadastro de produto"
                    sx={{ px: { xs: 2, sm: 4 } }}
                >
                    {ABAS.map((rotulo, indice) => (
                        <Tab key={rotulo} label={rotulo} id={`produto-aba-${indice}`}
                            aria-controls={`produto-painel-${indice}`} />
                    ))}
                </Tabs>
            )}
        >
            {carregandoProduto ? (
                <Box
                    sx={{
                        display: "grid",
                        minHeight: 280,
                        placeItems: "center",
                    }}
                >
                    <CircularProgress size={32}/>
                </Box>
            ) : (
                <Stack spacing={2.25} sx={{ "& input::placeholder, & textarea::placeholder": { color: "text.secondary", opacity: 1 } }}>
                    {mensagemErro && (
                        <Alert severity="error">
                            {mensagemErro}
                        </Alert>
                    )}

                    <PainelAbaProduto indice={0} ativo={rapido || abaAtual === 0} semAbas={rapido}>
                    <Stack spacing={1.5}>
                        <Typography variant="subtitle2">
                            {rapido ? "Cadastro rápido" : "Identificação"}
                        </Typography>

                        <Divider/>

                        <Box
                            sx={{
                                display: "grid",
                                gridTemplateColumns: {
                                    xs: "1fr",
                                    md: rapido ? "1fr" : "minmax(0, 1fr) minmax(260px, 300px)",
                                },
                                gap: 2,
                                alignItems: "start",
                            }}
                        >
                            <Stack spacing={1.5}>
                                <Box
                                    sx={{
                                        display: "grid",
                                        gridTemplateColumns: {
                                            xs: "1fr",
                                            sm: rapido ? "1fr" : "1fr 1fr",
                                        },
                                        gap: 1.5,
                                    }}
                                >
                                    {duplicando && <Box sx={{ gridColumn: "1 / -1" }}>
                                        <Typography variant="body2" sx={{ mb: 0.5 }}>Código interno</Typography>
                                        <RadioGroup aria-label="Origem do código interno" value={codigoAutomatico ? "automatico" : "manual"} onChange={(_, valor) => { setCodigoAutomatico(valor === "automatico"); alterarCampo("codigoInterno", ""); }}>
                                            <FormControlLabel value="automatico" control={<Radio />} label="Gerar automaticamente" />
                                            <FormControlLabel value="manual" control={<Radio />} label="Informar manualmente" />
                                        </RadioGroup>
                                        {codigoAutomatico && <Typography variant="caption" color="text.secondary">O código será gerado ao salvar.</Typography>}
                                    </Box>}
                                    {!rapido && (!duplicando || !codigoAutomatico) && <TextField
                                        label="Código interno"
                                        placeholder="SKU ou referência…"
                                        name="codigoInterno"
                                        autoComplete="off"
                                        value={formulario.codigoInterno}
                                        onChange={(e) =>
                                            alterarCampo(
                                                "codigoInterno",
                                                e.target.value
                                            )
                                        }
                                        error={Boolean(
                                            erros.codigoInterno
                                        )}
                                        helperText={
                                            erros.codigoInterno || (duplicando ? "Use um código ainda não utilizado nesta empresa." : editando
                                                ? produto?.codigoInterno?.trim()
                                                    ? "Deixe vazio para manter o código atual."
                                                    : "Produto legado sem código: informe um código para identificá-lo."
                                                : "Opcional: gerado automaticamente ao cadastrar.")
                                        }
                                        slotProps={{
                                            inputLabel: { shrink: true },
                                            htmlInput: {
                                                maxLength: 60,
                                                spellCheck: false,
                                                translate: "no",
                                            },
                                        }}
                                    />}

                                    <TextField
                                        label="Código de barras"
                                        placeholder="Ex.: 7891234567895…"
                                        name="codigoBarras"
                                        autoComplete="off"
                                        value={formulario.codigoBarras}
                                        onChange={(e) =>
                                            alterarCampo(
                                                "codigoBarras",
                                                e.target.value
                                            )
                                        }
                                        error={Boolean(
                                            erros.codigoBarras
                                        )}
                                        helperText={
                                            erros.codigoBarras || "Identificador GTIN/EAN do produto. Opcional."
                                        }
                                        slotProps={{
                                            inputLabel: { shrink: true },
                                            htmlInput: {
                                                maxLength: 60,
                                                spellCheck: false,
                                            },
                                        }}
                                    />
                                </Box>

                                <TextField
                                    required
                                    label="Nome"
                                    placeholder="Digite o nome do produto…"
                                    name="nome"
                                    autoComplete="off"
                                    autoFocus={!carregandoProduto && (rapido || abaAtual === 0)}
                                    value={formulario.nome}
                                    onChange={(e) =>
                                        alterarCampo(
                                            "nome",
                                            e.target.value
                                        )
                                    }
                                    error={Boolean(erros.nome)}
                                    helperText={erros.nome}
                                    slotProps={{
                                        inputLabel: { shrink: true },
                                        htmlInput: {
                                            maxLength: 150,
                                        },
                                    }}
                                />

                                {!rapido && <>
                                    <Typography variant="subtitle2" sx={{ pt: 0.5 }}>Classificação</Typography>
                                    <ClassificacaoProdutoCampos valor={classificacao} onChange={setClassificacao} disabled={salvando} />
                                    <Typography variant="subtitle2" sx={{ pt: 0.5 }}>Informações complementares</Typography>
                                </>}

                                {!rapido && <TextField
                                    label="Descrição"
                                    placeholder="Informe detalhes adicionais do produto…"
                                    name="descricao"
                                    autoComplete="off"
                                    value={formulario.descricao}
                                    onChange={(e) =>
                                        alterarCampo(
                                            "descricao",
                                            e.target.value
                                        )
                                    }
                                    error={Boolean(
                                        erros.descricao
                                    )}
                                    helperText={
                                        erros.descricao ??
                                        `${formulario.descricao.length}/2000`
                                    }
                                    multiline
                                    minRows={2}
                                    slotProps={{
                                        inputLabel: { shrink: true },
                                        htmlInput: {
                                            maxLength: 2000,
                                        },
                                    }}
                                />}
                            </Stack>

                            {!rapido && editando && produto && !duplicando ? <ProdutoGaleria produtoId={produto.id} /> : !rapido && <Stack spacing={0.75} sx={{ minWidth: 0, alignItems: { xs: "flex-start", md: "stretch" } }}>
                                <Typography variant="subtitle2">Imagem do produto</Typography>
                                <Box
                                    component="label"
                                    role="button"
                                    tabIndex={0}
                                    aria-label="Selecionar imagem do produto"
                                    onKeyDown={(evento) => {
                                        if (evento.key === "Enter" || evento.key === " ") {
                                            evento.preventDefault();
                                            evento.currentTarget.click();
                                        }
                                    }}
                                    sx={{
                                        width: { xs: 96, md: "100%" },
                                        aspectRatio: "1 / 1",
                                        border: "1px dashed",
                                        borderColor: "divider",
                                        borderRadius: 2,
                                        bgcolor: "action.hover",
                                        display: "flex",
                                        alignItems: "center",
                                        justifyContent: "center",
                                        overflow: "hidden",
                                        cursor: "pointer",
                                        transition: "0.2s",
                                        "&:hover": {
                                            bgcolor: "action.selected",
                                            borderColor: "primary.main",
                                        },
                                    }}
                                >
                                    <input
                                        type="file"
                                        name="imagem"
                                        accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
                                        hidden
                                        disabled={salvando || lendoImagem}
                                        onChange={selecionarImagem}
                                    />

                                    {previewImagem ? (
                                        <Box
                                            component="img"
                                            src={previewImagem}
                                            alt="Imagem do produto"
                                            sx={{
                                                width: "100%",
                                                height: "100%",
                                                objectFit: "cover",
                                            }}
                                        />
                                    ) : (
                                        <Typography
                                            variant="caption"
                                            color="text.secondary"
                                            align="center"
                                            sx={{px: 1.5}}
                                        >
                                            Clique para adicionar imagem
                                        </Typography>
                                    )}
                                </Box>

                                <Typography variant="caption" color="text.secondary">
                                    JPG, JPEG ou PNG até 10 MB; WebP até 2 MB.
                                </Typography>

                                {lendoImagem && (
                                    <Typography variant="caption" color="text.secondary" role="status">
                                        Carregando pré-visualização…
                                    </Typography>
                                )}

                                {erroImagem && <Alert severity="error">{erroImagem}</Alert>}

                                {arquivoImagem && (
                                    <Typography
                                        variant="caption"
                                        color="text.secondary"
                                        sx={{
                                            textAlign: "center",
                                            overflow: "hidden",
                                            textOverflow: "ellipsis",
                                            whiteSpace: "nowrap",
                                        }}
                                    >
                                        {arquivoImagem.name}
                                    </Typography>
                                )}

                                {previewImagem && (
                                    <Button
                                        type="button"
                                        size="small"
                                        aria-label="Remover imagem do produto"
                                        color="error"
                                        onClick={removerImagem}
                                        disabled={salvando || lendoImagem}
                                        sx={{
                                            textTransform: "none",
                                        }}
                                    >
                                        Remover imagem
                                    </Button>
                                )}
                            </Stack>}
                        </Box>
                    </Stack>
                    </PainelAbaProduto>

                    <PainelAbaProduto indice={1} ativo={rapido || abaAtual === 1} semAbas={rapido}>
                    <><Stack spacing={1}>
                        <Typography variant="subtitle2">
                            {rapido ? "Preços" : "Preços"}
                        </Typography>

                        <Box
                            sx={{
                                display: "grid",
                                gridTemplateColumns: {
                                    xs: "1fr",
                                    sm: rapido ? "1fr 1fr" : "minmax(140px, .7fr) minmax(0, 1fr) minmax(0, 1fr)",
                                },
                                gap: { xs: 1.5, md: 2 },
                                alignItems: "start",
                            }}
                        >
                            <TextField
                                required
                                label="Unidade de medida"
                                placeholder="Ex.: UN, KG, CX…"
                                name="unidadeMedida"
                                autoComplete="off"
                                value={formulario.unidadeMedida}
                                onChange={(e) =>
                                    alterarCampo(
                                        "unidadeMedida",
                                        e.target.value.toUpperCase()
                                    )
                                }
                                error={Boolean(
                                    erros.unidadeMedida
                                )}
                                helperText={
                                    erros.unidadeMedida ??
                                    "Unidade usada na venda e no estoque. Conversão de compra fica em Fornecedores."
                                }
                                slotProps={{
                                    inputLabel: { shrink: true },
                                    htmlInput: {
                                        maxLength: 10,
                                        spellCheck: false,
                                    },
                                }}
                            />
                            <CampoMonetario
                                required={!composto}
                                label="Preço de custo"
                                name="precoCusto"
                                disabled={composto}
                                autoComplete="off"
                                value={formulario.precoCusto}
                                onValueChange={valor => alterarCampo("precoCusto", valor)}
                                error={Boolean(
                                    erros.precoCusto
                                )}
                                placeholder="0,00"
                                helperText={erros.precoCusto || (composto ? "Calculado pelos componentes; o preço de venda não altera este custo." : "Custo cadastrado. Até 2 casas decimais.")}
                            />

                            <CampoMonetario
                                required
                                label="Preço de venda"
                                name="precoVenda"
                                autoComplete="off"
                                value={formulario.precoVenda}
                                onValueChange={valor => alterarCampo("precoVenda", valor)}
                                error={Boolean(
                                    erros.precoVenda
                                )}
                                helperText={erros.precoVenda || (composto ? "Definido por você, independente do custo e do preço da origem." : "Definido por você, independente do custo.")}
                                placeholder="Ex.: 1.250,90…"
                            />
                        </Box>
                        {!rapido && editando && produto?.id != null && <Stack
                            direction={{ xs: "column", sm: "row" }}
                            spacing={0.5}
                            sx={{ mt: 0.25, alignItems: { xs: "flex-start", sm: "center" }, justifyContent: "space-between" }}
                        >
                            <Button
                                type="button"
                                size="small"
                                variant="text"
                                startIcon={<HistoryRoundedIcon />}
                                onClick={() => setHistoricoPrecoAberto(true)}
                                disabled={salvando}
                                sx={{ textTransform: "none", ml: -1 }}
                            >
                                Histórico de preços
                            </Button>
                            {ultimaAlteracaoPreco && <Typography variant="caption" color="text.secondary">
                                Última alteração: {formatarDataHora(ultimaAlteracaoPreco)}
                            </Typography>}
                        </Stack>}
                    </Stack>

                    {!rapido && <Stack spacing={1}>
                        <Typography variant="subtitle2">
                            Estoque
                        </Typography>

                        <Box
                            sx={{
                                display: "grid",
                                gridTemplateColumns: {
                                    xs: "1fr",
                                    sm: "minmax(0, 1fr) minmax(220px, .75fr)",
                                    md: mostrarEstoqueInicial
                                        ? "minmax(0, 1fr) minmax(0, .75fr) minmax(0, .75fr)"
                                        : "minmax(0, 1fr) minmax(220px, .75fr)",
                                },
                                gap: { xs: 1.5, md: 3 },
                                alignItems: "center",
                            }}
                        >
                            <Box
                                sx={{
                                    display: "flex",
                                    alignItems: "center",
                                    justifyContent:
                                        "space-between",
                                    gap: 2,
                                    minHeight: 44,
                                    py: 0.5,
                                }}
                            >
                                <Box>
                                    <Typography
                                        variant="body2"
                                        sx={{
                                            fontWeight: 650,
                                        }}
                                    >
                                        Controla estoque
                                    </Typography>

                                    <Typography
                                        variant="caption"
                                        color="text.secondary"
                                    >
                                        A baixa só ocorre quando o estoque também está ativado para a empresa.
                                    </Typography>
                                </Box>

                                <Switch
                                    disabled={composto}
                                    checked={
                                        composto || formulario.controlaEstoque
                                    }
                                    onChange={(e) =>
                                        alterarControlaEstoque(
                                            e.target.checked
                                        )
                                    }
                                    slotProps={{
                                        input: {
                                            name: "controlaEstoque",
                                            "aria-label":
                                                "Controla estoque",
                                        },
                                    }}
                                />
                            </Box>

                            <CampoQuantidade
                                required={formulario.controlaEstoque}
                                label="Estoque mínimo"
                                name="estoqueMinimo"
                                autoComplete="off"
                                value={formulario.estoqueMinimo}
                                onValueChange={valor => alterarCampo("estoqueMinimo", valor)}
                                passo="1"
                                unidade={formulario.unidadeMedida}
                                placeholder="0,000"
                                error={Boolean(
                                    erros.estoqueMinimo
                                )}
                                helperText={
                                    erros.estoqueMinimo ??
                                    (formulario.controlaEstoque
                                        ? "Nível de alerta. Até 3 casas decimais."
                                        : "Não utilizado sem controle de estoque")
                                }
                                disabled={
                                    !formulario.controlaEstoque
                                }
                            />
                            {mostrarEstoqueInicial && <CampoQuantidade
                                label="Estoque inicial"
                                name="estoqueInicial"
                                autoComplete="off"
                                value={formulario.estoqueInicial}
                                onValueChange={valor => alterarCampo("estoqueInicial", valor)}
                                passo="1"
                                unidade={formulario.unidadeMedida}
                                placeholder="Opcional"
                                error={Boolean(erros.estoqueInicial)}
                                helperText={erros.estoqueInicial ?? "Opcional; quantidade informada acima de zero gera uma entrada no histórico."}
                            />}
                        </Box>

                        {(kitsDependentes?.length ?? 0) > 0 && formulario.controlaEstoque && (
                            <Alert severity="warning">
                                Este produto é componente de {kitsDependentes!.length === 1
                                    ? "1 Kit/Combo"
                                    : `${kitsDependentes!.length} Kits/Combos`}:{" "}
                                {kitsDependentes!.map((k) => k.nome).join(", ")}.
                                {" "}Desligar o controle de estoque impede a baixa automática desses kits na venda.
                            </Alert>
                        )}

                        <Box
                            sx={{
                                display: "flex",
                                alignItems: { xs: "flex-start", sm: "center" },
                                justifyContent: "space-between",
                                flexWrap: "wrap",
                                columnGap: 3,
                                rowGap: 0.5,
                                px: 1.5,
                                py: 1.25,
                                bgcolor: "action.hover",
                                borderRadius: 1.5,
                            }}
                        >
                            <Box>
                                <Typography variant="caption" color="text.secondary" sx={{ display: "block" }}>
                                    {mostrarEstoqueInicial ? "Saldo após cadastro:" : composto ? "Disponibilidade calculada" : "Saldo atual:"}
                                </Typography>
                                <Typography variant="h6" sx={{ fontWeight: 700, lineHeight: 1.25, fontVariantNumeric: "tabular-nums" }}>
                                    {produto && !duplicando ? numeroParaCampo(produto.composto ? produto.estoqueAtual : saldoFisicoExibido, 3) : composto ? "Calculada apÃ³s salvar a composiÃ§Ã£o" : mostrarEstoqueInicial ? numeroParaCampo(campoParaNumero(formulario.estoqueInicial, 3) ?? 0, 3) : "0,000"}
                                    {((produto && !duplicando && !composto) || mostrarEstoqueInicial) && <Typography component="span" variant="body2" color="text.secondary" sx={{ ml: 0.75, fontWeight: 500 }}>{formulario.unidadeMedida}</Typography>}
                                </Typography>
                            </Box>
                            {composto && produto && !duplicando && <Typography variant="body2">
                                <strong>Saldo fÃ­sico residual:</strong> {numeroParaCampo(saldoFisicoExibido, 3)} {formulario.unidadeMedida}
                            </Typography>}
                            {(editando || composto || mostrarEstoqueInicial) && <Typography variant="caption" color="text.secondary" sx={{ maxWidth: { xs: "100%", sm: "46ch" } }}>
                                {composto ? "Disponibilidade calculada a partir dos componentes." : editando ? "O ajuste registra uma movimenta\u00e7\u00e3o sem salvar os demais dados do cadastro." : "O estoque inicial informado ser\u00e1 registrado no hist\u00f3rico ao cadastrar."}
                            </Typography>}
                            {editando && produto && !duplicando && <Button type="button" size="small" variant="outlined" startIcon={preparandoAjuste ? <CircularProgress size={16} /> : <TuneRoundedIcon fontSize="small" />}
                                onClick={() => void abrirAjusteSaldo()} disabled={salvando || carregandoProduto || preparandoAjuste || Boolean(impedimentoAjuste)}>
                                {preparandoAjuste ? "Consultando saldo…" : composto ? "Ajustar residual" : "Ajustar saldo"}
                            </Button>}
                        </Box>
                        {editando && produto && !duplicando && Boolean(impedimentoAjuste) && <Typography variant="caption" color="text.secondary">{impedimentoAjuste}</Typography>}
                        {erroPrepararAjuste && <Alert severity="warning" role="alert">{erroPrepararAjuste}</Alert>}
                        {sucessoAjuste && <Alert severity="success" role="status" onClose={() => setSucessoAjuste("")}>{sucessoAjuste}</Alert>}
                    </Stack>}

                    {!rapido && <Stack spacing={1.5}>
                        <Typography variant="subtitle2">
                            Status
                        </Typography>

                        <Divider/>

                        <Box
                            sx={{
                                display: "flex",
                                alignItems: "center",
                                justifyContent:
                                    "space-between",
                                gap: 2,
                                minHeight: 44,
                                px: 1.5,
                                border: 1,
                                borderColor: "divider",
                                borderRadius: 2,
                            }}
                        >
                            <Box>
                                <Typography
                                    variant="body2"
                                    sx={{fontWeight: 650}}
                                >
                                    Produto ativo
                                </Typography>

                                <Typography
                                    variant="caption"
                                    color="text.secondary"
                                >
                                    Produtos inativos deixam de aparecer nas operações.
                                </Typography>
                            </Box>

                            <Switch
                                checked={formulario.ativo}
                                onChange={(e) =>
                                    alterarAtivo(
                                        e.target.checked
                                    )
                                }
                                slotProps={{
                                    input: {
                                        name: "ativo",
                                        "aria-label":
                                            "Produto ativo",
                                    },
                                }}
                            />
                        </Box>
                    </Stack>}
                    </>
                    </PainelAbaProduto>

                    <PainelAbaProduto indice={2} ativo={!rapido && abaAtual === 2} semAbas={rapido}>
                    <Stack spacing={1.5}>
                        <Typography variant="subtitle2">
                            Fornecedores
                        </Typography>

                        <Divider/>

                        <Stack direction={{ xs: "column", sm: "row" }} spacing={1} sx={{ alignItems: { sm: "flex-start" } }}>
                            <Box sx={{ flex: 1, minWidth: 0 }}>
                                <FornecedorAutocomplete value={fornecedor} name="fornecedorPrincipal" onChange={(f) => { setFornecedor(f); setErroVinculos(""); }}
                                    label="Fornecedor principal" disabled={salvando} mostrarErroConsulta
                                    helperText={produto?.fornecedor?.id === fornecedor?.id && produto?.fornecedor?.ativo === false
                                        ? "Fornecedor inativo. O vínculo atual pode ser mantido ou removido."
                                        : "Opcional. Pesquise um fornecedor cadastrado ou limpe para remover o vínculo."} />
                            </Box>
                            <Button type="button" size="small" variant="text" startIcon={<AddRoundedIcon />}
                                onClick={() => setCadastroFornecedorContextual({ tipo: "principal" })} disabled={salvando}
                                sx={{ minHeight: 40, textTransform: "none", whiteSpace: "nowrap" }}>
                                Cadastrar fornecedor
                            </Button>
                        </Stack>

                        <Box>
                            <Typography variant="body2" sx={{ fontWeight: 650 }}>
                                Fornecedores adicionais
                            </Typography>
                            <Typography variant="caption" color="text.secondary">
                                Código de referência/fabricante e fator de conversão que cada fornecedor usa para este produto.
                            </Typography>
                        </Box>

                        {vinculos.length === 0 && (
                            <Typography variant="body2" color="text.secondary">
                                Nenhum fornecedor adicional vinculado.
                            </Typography>
                        )}

                        {vinculos.map((linha, indice) => (
                            <Box key={indice}
                                sx={{
                                    display: "grid",
                                    gridTemplateColumns: {
                                        xs: "1fr",
                                        sm: "minmax(0, 1fr) 210px 140px 40px",
                                    },
                                    gap: 1.5,
                                    alignItems: "start",
                                }}>
                                <Stack spacing={0.25} sx={{ minWidth: 0 }}>
                                    <FornecedorAutocomplete
                                        value={linha.fornecedor}
                                        name={`fornecedorAdicional${indice}`}
                                        onChange={(f) => atualizarVinculo(indice, { fornecedor: f })}
                                        label={`Fornecedor adicional ${indice + 1}`}
                                        disabled={salvando}
                                        mostrarErroConsulta
                                    />
                                    <Button type="button" size="small" variant="text" startIcon={<AddRoundedIcon />}
                                        onClick={() => setCadastroFornecedorContextual({ tipo: "adicional", indice })} disabled={salvando}
                                        sx={{ alignSelf: "flex-start", textTransform: "none", px: 0.5 }}>
                                        Cadastrar fornecedor
                                    </Button>
                                </Stack>
                                <CampoTexto
                                    label="Cód. referência/fabricante"
                                    placeholder="Código usado pelo fornecedor…"
                                    name={`codigoReferencia${indice}`}
                                    autoComplete="off"
                                    value={linha.codigoReferencia}
                                    onChange={(e) => atualizarVinculo(indice, { codigoReferencia: e.target.value })}
                                    disabled={salvando}
                                    slotProps={{ htmlInput: { maxLength: 60 } }}
                                />
                                <CampoQuantidade canonico
                                    label="Qtd. por embalagem"
                                    name={`fatorConversao${indice}`}
                                    autoComplete="off"
                                    value={linha.fatorConversao}
                                    onValueChange={v => atualizarVinculo(indice, { fatorConversao: v })}
                                    disabled={salvando}
                                    placeholder="Ex.: 6,000…"
                                    helperText="1 embalagem = X unidades. Até 3 casas decimais."
                                />
                                <IconButton
                                    aria-label={`Remover fornecedor adicional ${indice + 1}`}
                                    onClick={() => removerVinculo(indice)}
                                    disabled={salvando}
                                    sx={{ mt: 0.25 }}
                                >
                                    <DeleteOutlineRoundedIcon />
                                </IconButton>
                            </Box>
                        ))}

                        <Box>
                            <Button
                                type="button"
                                variant="outlined"
                                size="small"
                                startIcon={<AddRoundedIcon />}
                                onClick={adicionarVinculo}
                                disabled={salvando}
                                sx={{ textTransform: "none" }}
                            >
                                Adicionar fornecedor
                            </Button>
                        </Box>

                        {erroVinculos && (
                            <Alert severity="error">
                                {erroVinculos}
                            </Alert>
                        )}
                    </Stack>
                    </PainelAbaProduto>

                    <PainelAbaProduto indice={3} ativo={!rapido && abaAtual === 3} semAbas={rapido}>
                    <Stack spacing={1.5}>
                        <Typography variant="subtitle2">Composição do produto</Typography>

                        <Divider/>

                        <FormControlLabel control={<Switch checked={composto} disabled={editandoKit || salvando || !suportaKit} onChange={(_, v) => {
                            setComposto(v); setErroRapido("");
                            if (!v) { setFinalidadeComposicao("kit"); setEquivalenciaAvulsa(""); }
                        }} />} label="Produto composto (Kit/Combo)" />
                        {duplicando && produto?.composto && <Alert severity="info">A composição e o custo calculado do Kit/Combo original não são copiados. Configure os componentes antes de criar um novo Kit/Combo.</Alert>}
                        {!suportaKit && !editandoKit && <Typography variant="caption" color="text.secondary">Kit/Combo requer API atualizada e disponível. Reabra o formulário após a atualização.</Typography>}
                        {convertendoParaKit && carregandoContextoConversao && <Typography variant="caption" color="text.secondary" role="status">Analisando situação atual do produto…</Typography>}
                        {convertendoParaKit && erroContextoConversao && <Alert severity="warning" action={<Button color="inherit" size="small" onClick={() => setTentativaContextoConversao(n => n + 1)}>Tentar novamente</Button>}>{erroContextoConversao}</Alert>}
                        {bloqueadoPorKitAninhado && (
                            <Alert severity="error">
                                Este produto é componente de {kitsDependentesConversao.length === 1 ? "1 Kit/Combo" : `${kitsDependentesConversao.length} Kits/Combos`}: {kitsDependentesConversao.map(k => k.nome).join(", ")}. Kits aninhados não são permitidos; remova-o dessas composições antes de convertê-lo.
                            </Alert>
                        )}
                        {convertendoParaKit && !bloqueadoPorKitAninhado && (() => {
                            const saldoResidual = contextoConversao?.saldoFisicoAtual ?? produto?.saldoFisico ?? produto?.estoqueAtual ?? 0;
                            const unidade = contextoConversao?.unidadeMedida ?? produto?.unidadeMedida ?? "UN";
                            const custoAtual = contextoConversao?.precoCustoAtual ?? produto?.precoCusto ?? 0;
                            const controlaAtual = contextoConversao?.controlaEstoqueAtual ?? produto?.controlaEstoque ?? true;
                            const qtdBr = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 3 });
                            const moedaBr = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
                            return (
                                <Stack spacing={1}>
                                    {saldoResidual !== 0 && (
                                        <Alert severity="warning">
                                            Este produto possui saldo físico residual de {qtdBr.format(saldoResidual)} {unidade}. Ele será preservado separadamente (sem zeramento automático e sem somar ao Kit/Combo) e poderá ser regularizado em Estoque → Saldo.
                                        </Alert>
                                    )}
                                    {(contextoConversao?.possuiVendasAnteriores || contextoConversao?.possuiMovimentacoesAnteriores) && (
                                        <Alert severity="info">
                                            Vendas, movimentações e entradas anteriores serão preservadas com suas regras originais (inclusive cancelamentos e devoluções).
                                        </Alert>
                                    )}
                                    <Alert severity="info">
                                        {custoAtual > 0
                                            ? `O preço de custo cadastral (${moedaBr.format(custoAtual)}) passará a ser calculado pelos componentes. `
                                            : "O custo do Kit/Combo será calculado automaticamente pelos componentes. "}
                                        {!controlaAtual
                                            ? "O controle de estoque será ativado automaticamente, com disponibilidade definida pelos componentes."
                                            : "A disponibilidade passará a ser calculada pelo menor estoque disponível entre os componentes."}
                                    </Alert>
                                    {contextoConversao?.publicadoLojaVirtual && (
                                        <Alert severity="warning">
                                            Este produto está publicado na Loja Virtual e será despublicado automaticamente ao salvar, pois Kits/Combos são inelegíveis na loja.
                                        </Alert>
                                    )}
                                    {contextoConversao?.possuiEntradasRascunho && (
                                        <Alert severity="warning">
                                            Há {contextoConversao.quantidadeEntradasRascunho} entrada(s) de mercadoria em rascunho com este produto. Elas não poderão ser confirmadas após a conversão.
                                        </Alert>
                                    )}
                                    {contextoConversao?.possuiVendasAbertas && (
                                        <Alert severity="warning">
                                            Há {contextoConversao.quantidadeVendasAbertas} venda(s) em aberto com este produto. Após a conversão, será necessário remover e reincluir o item nessas vendas.
                                        </Alert>
                                    )}
                                </Stack>
                            );
                        })()}
                        {composto && !bloqueadoPorKitAninhado && <ComposicaoProdutoCampos
                            produtoId={duplicando ? undefined : produto?.id}
                            carregarExistente={Boolean(produto?.composto && !duplicando)}
                            valor={componentes}
                            onChange={setComponentes}
                            disabled={salvando}
                            unidadeProduto={formulario.unidadeMedida}
                            finalidade={finalidadeComposicao}
                            onFinalidadeChange={setFinalidadeComposicao}
                            equivalencia={equivalenciaAvulsa}
                            onEquivalenciaChange={setEquivalenciaAvulsa}
                            nomeProduto={formulario.nome}
                            onCriarProduto={() => setCadastroComponenteAberto(true)}
                        />}
                    </Stack>
                    </PainelAbaProduto>

                    <PainelAbaProduto indice={4} ativo={!rapido && abaAtual === 4} semAbas={rapido}>
                    <Stack spacing={1.5}>
                        <Typography variant="subtitle2">
                            Fiscal
                        </Typography>

                        <Divider/>

                        <Box sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" }, gap: 1.5 }}>
                            <TextField label="NCM" name="ncm" autoComplete="off" placeholder="Ex.: 10011010…" value={formulario.ncm} onChange={e => alterarCampo("ncm", e.target.value)} error={Boolean(erros.ncm)} helperText={erros.ncm || "Metadado fiscal opcional. Informe 8 dígitos."} slotProps={{ inputLabel: { shrink: true }, htmlInput: { maxLength: 8, inputMode: "numeric", spellCheck: false } }} />
                            <TextField label="CEST" name="cest" autoComplete="off" placeholder="Ex.: 0100300…" value={formulario.cest} onChange={e => alterarCampo("cest", e.target.value)} error={Boolean(erros.cest)} helperText={erros.cest || "Metadado fiscal opcional. Informe 7 dígitos."} slotProps={{ inputLabel: { shrink: true }, htmlInput: { maxLength: 7, inputMode: "numeric", spellCheck: false } }} />
                        </Box>
                    </Stack>
                    </PainelAbaProduto>
                </Stack>
            )}
        </CadastroDialog>
        {produtoParaAjuste && <AjusteSaldoProdutoDialog produto={produtoParaAjuste} ultimaMovimentacaoIdEsperada={ultimaMovimentacaoEsperada} onClose={() => setProdutoParaAjuste(null)} onAtualizado={registrarSaldoAjustado} />}
        <HistoricoPrecoProdutoDrawer
            produtoId={editando ? produto?.id ?? null : null}
            aberto={historicoPrecoAberto}
            onFechar={() => setHistoricoPrecoAberto(false)}
        />
        {cadastroFornecedorContextual && <FornecedorForm modo="rapido" onFechar={() => setCadastroFornecedorContextual(null)}
            onSalvo={novo => {
                const alvo = cadastroFornecedorContextual;
                if (alvo.tipo === "principal") setFornecedor(novo);
                else setVinculos(atuais => atuais.map((linha, indice) => indice === alvo.indice ? { ...linha, fornecedor: novo } : linha));
                setErroVinculos("");
                setCadastroFornecedorContextual(null);
            }} />}
        {cadastroComponenteAberto && <ProdutoForm aberto modo="rapido"
            dadosIniciais={finalidadeComposicao === "avulsa" ? { unidadeMedida: "UN" } : undefined}
            onFechar={() => setCadastroComponenteAberto(false)}
            onSalvo={novo => {
                if (novo.composto || !novo.ativo || !novo.controlaEstoque || (finalidadeComposicao === "avulsa" && !unidadeUn(novo.unidadeMedida))) {
                    setErroRapido(finalidadeComposicao === "avulsa"
                        ? "O produto foi cadastrado. Para vinculá-lo como origem, ele precisa ser simples, ativo, controlar estoque e usar unidade UN."
                        : "O produto foi cadastrado, mas precisa ser simples, ativo e controlar estoque para entrar na composição.");
                    return;
                }
                const linha: LinhaComposicao = {
                    produtoId: novo.id, nome: novo.nome, unidadeEstoque: novo.unidadeMedida,
                    unidade: finalidadeComposicao === "avulsa" ? "UN" : novo.unidadeMedida,
                    quantidade: finalidadeComposicao === "avulsa" ? "" : "1", fator: "1",
                    precoCusto: novo.precoCusto, estoqueAtual: novo.estoqueAtual,
                };
                setComponentes(atuais => {
                    const linhas = atuais ?? [];
                    if (linhas.some(item => item.produtoId === novo.id)) return linhas;
                    return finalidadeComposicao === "avulsa" ? [linha] : [...linhas, linha];
                });
                if (finalidadeComposicao === "avulsa") setEquivalenciaAvulsa("");
                setCadastroComponenteAberto(false);
            }} />}
        <DialogoConfirmacaoCritica
            pendencia={pendencia}
            kitsDependentes={kitsDependentes}
            onConfirmar={confirmarPendencia}
            onCancelar={() => setPendencia(null)}
        />
        <Dialog
            open={confirmacaoConversao !== null}
            onClose={salvando ? undefined : () => setConfirmacaoConversao(null)}
            fullWidth
            maxWidth="sm"
            aria-labelledby="produto-conversao-kit-titulo"
        >
            <DialogTitle id="produto-conversao-kit-titulo">Confirmar conversão para Kit/Combo?</DialogTitle>
            <DialogContent>
                <Stack spacing={1.25}>
                    <Typography variant="body2">
                        O produto <strong>{produto?.nome}</strong> será convertido em Kit/Combo mantendo seu código, preço de venda e histórico cadastral:
                    </Typography>
                    <Stack component="ul" spacing={0.75} sx={{ pl: 2.5, m: 0 }}>
                        {consequenciasConversao.map((texto, idx) => (
                            <Typography component="li" key={idx} variant="body2" color="text.secondary">
                                {texto}
                            </Typography>
                        ))}
                    </Stack>
                </Stack>
            </DialogContent>
            <DialogActions sx={{ flexWrap: "wrap", gap: 1 }}>
                <Button onClick={() => setConfirmacaoConversao(null)} disabled={salvando}>Voltar e revisar</Button>
                <Button
                    variant="contained"
                    color="primary"
                    disabled={salvando}
                    onClick={() => {
                        const dados = confirmacaoConversao;
                        setConfirmacaoConversao(null);
                        if (dados) void concluirEnvio(dados);
                    }}
                >
                    Confirmar conversão
                </Button>
            </DialogActions>
        </Dialog>
        </>
    );
}

function DialogoConfirmacaoCritica({
    pendencia,
    kitsDependentes,
    onConfirmar,
    onCancelar,
}: {
    pendencia: { campo: "controlaEstoque" | "ativo"; valor: boolean } | null;
    kitsDependentes: KitDependente[] | null;
    onConfirmar: () => void;
    onCancelar: () => void;
}) {
    const kits = kitsDependentes ?? [];
    const desligandoEstoque = pendencia?.campo === "controlaEstoque";

    return (
        <Dialog
            open={pendencia !== null}
            onClose={onCancelar}
            fullWidth
            maxWidth="sm"
            aria-labelledby="produto-alerta-critico-titulo"
        >
            <DialogTitle id="produto-alerta-critico-titulo">
                {desligandoEstoque ? "Desativar controle de estoque?" : "Inativar produto?"}
            </DialogTitle>
            <DialogContent>
                <Stack spacing={1.5}>
                    <Typography variant="body2">
                        {desligandoEstoque
                            ? "O produto deixará de controlar saldo e estoque mínimo, e as vendas não vão mais baixar o estoque dele."
                            : "Produtos inativos deixam de aparecer no PDV, nas buscas e nas novas operações."}
                    </Typography>
                    {kits.length > 0 && (
                        <Alert severity="warning">
                            Este produto é componente de{" "}
                            {kits.length === 1 ? "1 Kit/Combo" : `${kits.length} Kits/Combos`}:{" "}
                            {kits.map((k) => k.nome).join(", ")}.
                            {desligandoEstoque
                                ? " Desativar o controle de estoque fará a venda desses kits falhar até que a composição seja revisada."
                                : " A venda desses kits será bloqueada enquanto o componente estiver inativo."}
                        </Alert>
                    )}
                    <Typography variant="caption" color="text.secondary">
                        O cadastro pode ser ajustado novamente a qualquer momento.
                    </Typography>
                </Stack>
            </DialogContent>
            <DialogActions sx={{ flexWrap: "wrap", gap: 1 }}>
                <Button onClick={onCancelar}>Manter como está</Button>
                <Button onClick={onConfirmar} color="warning" variant="contained">
                    {desligandoEstoque ? "Entendi, desativar controle" : "Entendi, inativar"}
                </Button>
            </DialogActions>
        </Dialog>
    );
}

export default ProdutoForm;
