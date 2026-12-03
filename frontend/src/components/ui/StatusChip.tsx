import { Box, Chip, useTheme } from "@mui/material";
import type { ReactNode } from "react";

type StatusTone = "success" | "warning" | "error" | "info" | "neutral";

type StatusMeta = {
    tone: StatusTone;
    rotulo: string;
};

const statusMap: Record<string, StatusMeta> = {
    ATIVO: { tone: "success", rotulo: "Ativo" },
    ATIVA: { tone: "success", rotulo: "Ativa" },
    FATURADA: { tone: "success", rotulo: "Faturada" },
    CONFIRMADA: { tone: "success", rotulo: "Confirmada" },
    PAGO: { tone: "success", rotulo: "Pago" },
    PAGA: { tone: "success", rotulo: "Paga" },
    RECEBIDA: { tone: "success", rotulo: "Recebida" },
    LIQUIDADO: { tone: "success", rotulo: "Liquidado" },
    NORMAL: { tone: "success", rotulo: "Normal" },
    PENDENTE: { tone: "warning", rotulo: "Pendente" },
    BAIXO: { tone: "warning", rotulo: "Estoque baixo" },
    PARCIALMENTE_PAGA: { tone: "warning", rotulo: "Parcial" },
    ABERTA: { tone: "info", rotulo: "Aberta" },
    ABERTO: { tone: "info", rotulo: "Aberto" },
    RASCUNHO: { tone: "info", rotulo: "Rascunho" },
    PARCIAL: { tone: "info", rotulo: "Parcial" },
    VENCIDA: { tone: "error", rotulo: "Vencida" },
    CANCELADO: { tone: "error", rotulo: "Cancelado" },
    CANCELADA: { tone: "error", rotulo: "Cancelada" },
    ZERADO: { tone: "error", rotulo: "Zerado" },
    NEGATIVO: { tone: "error", rotulo: "Negativo" },
    INATIVO: { tone: "neutral", rotulo: "Inativo" },
    INATIVA: { tone: "neutral", rotulo: "Inativa" },
    "SEM CONTROLE": { tone: "neutral", rotulo: "Sem controle" },
};

export interface StatusChipProps {
    status: string;
    label?: ReactNode;
}

export default function StatusChip({ status, label }: StatusChipProps) {
    const theme = useTheme();
    const chave = status.trim().toLocaleUpperCase();
    const meta = statusMap[chave];
    const tone: StatusTone = meta?.tone ?? "neutral";
    const textoExibido = label ?? meta?.rotulo ?? status;
    const isDark = theme.palette.mode === "dark";

    const palette =
        tone === "neutral"
            ? theme.palette.text.secondary
            : isDark
              ? theme.palette[tone].main
              : theme.palette[tone].dark;
    const dotColor = tone === "neutral" ? theme.palette.text.secondary : theme.palette[tone].main;
    const background = tone === "neutral" ? theme.palette.action.hover : theme.palette[tone].light;

    return (
        <Chip
            size="small"
            label={
                <Box component="span" sx={{ display: "inline-flex", alignItems: "center", gap: 0.75 }}>
                    <Box
                        component="span"
                        aria-hidden="true"
                        sx={{ width: 6, height: 6, flex: "0 0 6px", borderRadius: "50%", bgcolor: dotColor }}
                    />
                    <span>{textoExibido}</span>
                </Box>
            }
            sx={{
                height: 24,
                borderRadius: 999,
                bgcolor: background,
                color: palette,
                fontWeight: 600,
                "& .MuiChip-label": { px: 1, display: "inline-flex", alignItems: "center" },
            }}
        />
    );
}
