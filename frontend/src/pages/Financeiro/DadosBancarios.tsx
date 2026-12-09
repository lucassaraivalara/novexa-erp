import { Box, Tab, Tabs } from "@mui/material";
import { useSearchParams } from "react-router-dom";
import PageContainer from "../../components/layout/PageContainer";
import PageHeader from "../../components/ui/PageHeader";
import BancoTab from "./BancoTab";
import AgenciaTab from "./AgenciaTab";
import ContaBancariaTab from "./ContaBancariaTab";

const abas = [
    { id: "bancos", label: "Bancos" },
    { id: "agencias", label: "Agências" },
    { id: "contas", label: "Contas Bancárias" },
] as const;

export default function DadosBancarios() {
    const [parametros, setParametros] = useSearchParams();
    const indiceAba = abas.findIndex((item) => item.id === parametros.get("aba"));
    const aba = indiceAba < 0 ? 0 : indiceAba;
    const selecionada = abas[aba];

    return (
        <PageContainer>
            <PageHeader
                titulo="Dados bancários"
                descricao="Cadastre a identidade bancária: bancos, agências e contas. Saldos e extratos ficam em Contas e saldos."
            />

            <Tabs
                value={selecionada.id}
                onChange={(_, valor: string) => {
                    const proximos = new URLSearchParams(parametros);
                    if (valor === abas[0].id) proximos.delete("aba");
                    else proximos.set("aba", valor);
                    setParametros(proximos);
                }}
                variant="scrollable"
                scrollButtons="auto"
                aria-label="Cadastros de dados bancários"
                sx={{ borderBottom: 1, borderColor: "divider" }}
            >
                {abas.map((item) => (
                    <Tab key={item.id} value={item.id} label={item.label} id={`tab-${item.id}`} aria-controls={`tabpanel-${item.id}`} />
                ))}
            </Tabs>

            <Box role="tabpanel" id={`tabpanel-${selecionada.id}`} aria-labelledby={`tab-${selecionada.id}`}>
                {aba === 0 && <BancoTab />}
                {aba === 1 && <AgenciaTab />}
                {aba === 2 && <ContaBancariaTab />}
            </Box>
        </PageContainer>
    );
}

