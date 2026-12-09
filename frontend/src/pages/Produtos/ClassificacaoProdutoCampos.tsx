import { useState, type FormEvent } from "react";
import { Alert, Autocomplete, Box, Button, Stack, TextField, Typography } from "@mui/material";
import AddRoundedIcon from "@mui/icons-material/AddRounded";
import CadastroDialog from "../../components/ui/CadastroDialog";
import { useRemoteSearch } from "../../hooks/useRemoteSearch";
import { listarCategorias, listarSubcategorias, mensagemCategoria, salvarCategoria, salvarSubcategoria } from "../../services/categoriaProdutoService";
import { listarMarcas, mensagemMarca, salvarMarca } from "../../services/marcaService";
import type { CategoriaProduto, SubcategoriaProduto } from "../../types/categoriaProduto";
import type { Marca } from "../../types/marca";
import type { ClassificacaoProduto } from "./classificacaoProdutoUtils";

type TipoClassificacao = "categoria" | "subcategoria" | "marca";
type Opcao = CategoriaProduto | SubcategoriaProduto | Marca;

function nomeTipo(tipo: TipoClassificacao) {
    return tipo === "categoria" ? "categoria" : tipo === "subcategoria" ? "subcategoria" : "marca";
}

function CadastroRapidoClassificacao({ tipo, categoria, onFechar, onSalvo }: {
    tipo: TipoClassificacao; categoria: CategoriaProduto | null; onFechar: () => void; onSalvo: (valor: Opcao) => void;
}) {
    const [nome, setNome] = useState("");
    const [erro, setErro] = useState("");
    const [salvando, setSalvando] = useState(false);
    const titulo = `Nova ${nomeTipo(tipo)}`;

    async function enviar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        if (salvando) return;
        const limpo = nome.trim();
        if (!limpo || limpo.length > 100) {
            setErro("Informe um nome de até 100 caracteres.");
            return;
        }
        if (tipo === "subcategoria" && !categoria) {
            setErro("Selecione uma categoria no cadastro do produto.");
            return;
        }
        setSalvando(true);
        setErro("");
        try {
            const dados = { nome: limpo, ativo: true };
            const criado = tipo === "categoria" ? await salvarCategoria(null, dados)
                : tipo === "subcategoria" && categoria ? await salvarSubcategoria(null, { ...dados, categoriaId: categoria.id })
                    : await salvarMarca(null, dados);
            onSalvo(criado);
        } catch (e) {
            setErro(tipo === "marca"
                ? mensagemMarca(e, "Não foi possível cadastrar a marca.")
                : mensagemCategoria(e, `Não foi possível cadastrar a ${nomeTipo(tipo)}.`));
        } finally {
            setSalvando(false);
        }
    }

    return <CadastroDialog aberto variante="compact" titulo={titulo}
        descricao={tipo === "subcategoria" ? `Vinculada à categoria ${categoria?.nome ?? "selecionada"}.` : "A nova classificação ficará disponível neste produto após salvar."}
        salvando={salvando} onFechar={onFechar} onSubmit={enviar} textoSalvar="Cadastrar">
        <Stack spacing={1.5}>
            {erro && <Alert severity="error">{erro}</Alert>}
            <TextField autoFocus required label={`Nome da ${nomeTipo(tipo)}`} value={nome} disabled={salvando}
                onChange={e => { setNome(e.target.value); setErro(""); }} slotProps={{ htmlInput: { maxLength: 100 } }} />
            {tipo === "subcategoria" && <Typography variant="body2" color="text.secondary">Categoria: {categoria?.nome ?? "selecione uma categoria no formulário principal"}</Typography>}
        </Stack>
    </CadastroDialog>;
}

export { Seletor as SeletorClassificacaoProduto };
function Seletor({ tipo, value, categoriaId, onChange, disabled, onNovo }: {
    tipo: TipoClassificacao; value: Opcao | null; categoriaId?: number;
    onChange: (valor: Opcao | null) => void; disabled?: boolean; onNovo?: () => void;
}) {
    const [opcoes, setOpcoes] = useState<Opcao[]>([]);
    const [erro, setErro] = useState("");
    const label = tipo === "categoria" ? "Categoria" : tipo === "subcategoria" ? "Subcategoria" : "Marca";
    const dependeCategoria = tipo === "subcategoria" && !categoriaId;
    const busca = useRemoteSearch<Opcao>({ minLength: 0, enabled: !dependeCategoria,
        search: async (termo, signal) => {
            const params = { termo, page: 0, size: 25, sort: "nome,asc" };
            const pagina = tipo === "categoria" ? await listarCategorias(params, signal)
                : tipo === "marca" ? await listarMarcas(params, signal)
                : await listarSubcategorias({ ...params, categoriaId }, signal);
            if (!Array.isArray(pagina.items)) throw new Error("Resposta de consulta inválida.");
            return pagina.items;
        },
        onResults: itens => { setOpcoes(itens); setErro(""); },
        onError: e => { setOpcoes([]); setErro(tipo === "marca"
            ? mensagemMarca(e, `Não foi possível consultar ${label.toLowerCase()}.`)
            : mensagemCategoria(e, `Não foi possível consultar ${label.toLowerCase()}.`)); },
    });
    const disponiveis = value && !opcoes.some(o => o.id === value.id) ? [value, ...opcoes] : opcoes;
    return <Stack spacing={0.25} sx={{ minWidth: 0 }}>
        <Autocomplete value={value} options={disponiveis} disabled={disabled || dependeCategoria} loading={busca.loading}
            onChange={(_, item) => onChange(item)} isOptionEqualToValue={(a, b) => a.id === b.id}
            getOptionLabel={item => `${item.nome}${item.ativo ? "" : " (inativa)"}`} filterOptions={items => items}
            onInputChange={(_, texto, motivo) => { if (motivo === "input" || motivo === "clear") busca.setTerm(texto); }}
            noOptionsText={erro ? "Consulta indisponível" : "Nenhum cadastro encontrado"}
            renderInput={params => <TextField {...params} label={label} size="small" error={!!erro}
                helperText={dependeCategoria ? "Selecione a categoria." : "Opcional. Pesquise pelo nome."} />} />
        {onNovo && <Button type="button" size="small" variant="text" startIcon={<AddRoundedIcon />} disabled={disabled || dependeCategoria}
            onClick={onNovo} sx={{ alignSelf: "flex-start", textTransform: "none", px: 0.5 }}>
            Nova {nomeTipo(tipo)}
        </Button>}
        {erro && <Alert severity="error" action={<Button type="button" color="inherit" size="small" onClick={busca.refresh}>Tentar novamente</Button>}>{erro}</Alert>}
    </Stack>;
}

export default function ClassificacaoProdutoCampos({ valor, onChange, disabled }: {
    valor: ClassificacaoProduto; onChange: (valor: ClassificacaoProduto) => void; disabled?: boolean;
}) {
    const [tipoCadastro, setTipoCadastro] = useState<TipoClassificacao | null>(null);
    function selecionarCriado(item: Opcao) {
        if (tipoCadastro === "categoria") onChange({ ...valor, categoria: item as CategoriaProduto, subcategoria: null });
        if (tipoCadastro === "subcategoria") onChange({ ...valor, subcategoria: item as SubcategoriaProduto });
        if (tipoCadastro === "marca") onChange({ ...valor, marca: item as Marca });
        setTipoCadastro(null);
    }
    return <>
        <Box sx={{ display: "grid", gridTemplateColumns: { xs: "minmax(0, 1fr)", sm: "repeat(3, minmax(0, 1fr))" }, gap: 1.5, minWidth: 0 }}>
            <Seletor tipo="categoria" value={valor.categoria} disabled={disabled} onNovo={() => setTipoCadastro("categoria")}
                onChange={categoria => onChange({ ...valor, categoria: categoria as CategoriaProduto | null, subcategoria: categoria?.id === valor.categoria?.id ? valor.subcategoria : null })} />
            <Seletor key={valor.categoria?.id ?? "sem-categoria"} tipo="subcategoria" value={valor.subcategoria} categoriaId={valor.categoria?.id}
                disabled={disabled} onNovo={() => setTipoCadastro("subcategoria")} onChange={subcategoria => onChange({ ...valor, subcategoria: subcategoria as SubcategoriaProduto | null })} />
            <Seletor tipo="marca" value={valor.marca} disabled={disabled} onNovo={() => setTipoCadastro("marca")}
                onChange={marca => onChange({ ...valor, marca: marca as Marca | null })} />
        </Box>
        {tipoCadastro && <CadastroRapidoClassificacao tipo={tipoCadastro} categoria={valor.categoria} onFechar={() => setTipoCadastro(null)} onSalvo={selecionarCriado} />}
    </>;
}
