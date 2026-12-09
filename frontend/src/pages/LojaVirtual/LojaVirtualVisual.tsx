import type { ReactNode } from "react";
import { Box, Breadcrumbs, Button, Paper, Stack, Typography } from "@mui/material";
import StorefrontOutlinedIcon from "@mui/icons-material/StorefrontOutlined";
import Inventory2OutlinedIcon from "@mui/icons-material/Inventory2Outlined";
import WarningAmberRoundedIcon from "@mui/icons-material/WarningAmberRounded";
import LinkRoundedIcon from "@mui/icons-material/LinkRounded";
import ImageNotSupportedOutlinedIcon from "@mui/icons-material/ImageNotSupportedOutlined";
import { Link } from "react-router-dom";

export function LojaCabecalho({ titulo, descricao, acao, onVoltar }: { titulo: string; descricao: string; acao?: ReactNode; onVoltar?: () => void }) {
    return <Stack spacing={3}>
        <Breadcrumbs aria-label="Navegação da loja virtual" separator="›" sx={{ fontSize: 14 }}>
            <Box component={Link} to="/pdv" sx={{ color: "primary.main", textDecoration: "none", fontWeight: 600 }}>Vender</Box>
            {onVoltar ? <Button size="small" color="inherit" onClick={onVoltar}>Minha Loja Virtual</Button> : <Typography variant="body2" sx={{ fontWeight: 600 }}>Minha Loja Virtual</Typography>}
            {onVoltar && <Typography variant="body2">Produtos</Typography>}
        </Breadcrumbs>
        <Stack direction={{ xs: "column", md: "row" }} spacing={2} sx={{ alignItems: { md: "center" }, justifyContent: "space-between", pb: 1 }}>
            <Stack direction="row" spacing={2} sx={{ alignItems: "center", minWidth: 0 }}>
                <Box sx={{ width: { xs: 48, sm: 68 }, height: { xs: 48, sm: 68 }, flexShrink: 0, bgcolor: "primary.light", color: "primary.main", borderRadius: 2, display: "grid", placeItems: "center" }}><StorefrontOutlinedIcon sx={{ fontSize: 34 }} /></Box>
                <Box sx={{ minWidth: 0 }}><Typography component="h1" sx={{ fontSize: { xs: 24, sm: 32 }, lineHeight: 1.25, fontWeight: 700, overflowWrap: "anywhere" }}>{titulo}</Typography><Typography color="text.secondary" sx={{ mt: 0.5 }}>{descricao}</Typography></Box>
            </Stack>
            {acao}
        </Stack>
    </Stack>;
}

export function LojaIndicadores({ itens }: { itens: { titulo: string; valor: number | string | null; detalhe?: string; tipo: "loja" | "produto" | "aviso" | "integracao" | "imagem"; onClick?: () => void; selecionado?: boolean; disabled?: boolean }[] }) {
    const icones = { loja: StorefrontOutlinedIcon, produto: Inventory2OutlinedIcon, aviso: WarningAmberRoundedIcon, integracao: LinkRoundedIcon, imagem: ImageNotSupportedOutlinedIcon };
    return <Box sx={{ display: "grid", gridTemplateColumns: { xs: "repeat(2, minmax(0, 1fr))", lg: "repeat(4, minmax(0, 1fr))" }, gap: { xs: 1.5, sm: 2 } }}>
        {itens.map(item => { const Icone = icones[item.tipo]; return <Paper key={item.titulo} variant="outlined" component={item.onClick ? "button" : "div"}
            type={item.onClick ? "button" : undefined} aria-pressed={item.onClick ? Boolean(item.selecionado) : undefined}
            onClick={item.onClick} disabled={item.onClick ? item.disabled : undefined} sx={{ p: { xs: 1.5, sm: 2 }, borderRadius: 2, display: "flex", flexDirection: { xs: "column", sm: "row" }, gap: { xs: 1, sm: 2 }, minWidth: 0, minHeight: 122, boxShadow: "0 2px 6px rgba(16,24,40,.03)",
            ...(item.onClick && {
                minHeight: 0, flexDirection: "row", alignItems: "center", textAlign: "left", font: "inherit",
                gap: 1, p: { xs: 1, sm: 1.5 }, boxShadow: "none",
                cursor: item.disabled ? "default" : "pointer", opacity: item.disabled ? 0.65 : 1,
                borderColor: item.selecionado ? "primary.main" : "divider",
                bgcolor: item.selecionado ? "action.selected" : "background.paper",
                "&:hover:not(:disabled)": { borderColor: "primary.main", bgcolor: item.selecionado ? "action.selected" : "action.hover" },
                "&:focus-visible": { outline: "2px solid", outlineColor: "primary.main", outlineOffset: 2 },
            }) }}>
            <Box component="span" sx={{ width: item.onClick ? { xs: 26, sm: 36 } : 50, height: item.onClick ? { xs: 26, sm: 36 } : 50, flexShrink: 0, borderRadius: 2, display: "grid", placeItems: "center", color: item.tipo === "aviso" ? "warning.main" : "primary.main", bgcolor: item.tipo === "aviso" ? "warning.light" : "primary.light" }}><Icone sx={{ fontSize: item.onClick ? { xs: 18, sm: 22 } : 28 }} /></Box>
            <Box component="span" sx={{ minWidth: 0 }}><Typography component="span" variant="body2" sx={{ display: "block", fontWeight: 600, fontSize: { xs: 13, sm: 14 } }}>{item.titulo}</Typography><Typography component="span" sx={{ display: "block", fontSize: item.onClick ? { xs: 20, sm: 24 } : { xs: 26, sm: 32 }, lineHeight: 1.3, fontWeight: 700, fontVariantNumeric: "tabular-nums", my: 0.25 }}>{item.valor ?? "—"}</Typography>{item.detalhe && <Typography variant="caption" color="text.secondary">{item.detalhe}</Typography>}</Box>
        </Paper>; })}
    </Box>;
}
