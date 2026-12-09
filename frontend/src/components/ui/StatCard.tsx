import { Box, Paper, Skeleton, Stack, Typography, useTheme } from "@mui/material";
import type { ReactNode } from "react";
import { layoutTokens } from "../layout/layoutTokens";

export type KpiTone = "neutral" | "primary" | "success" | "warning" | "error" | "info";

export interface KpiCardProps {
    titulo: string;
    valor: ReactNode;
    detalhe?: string;
    descricao?: string;
    cor?: string;
    aoClicar?: () => void;
    onClick?: () => void;
    tone?: KpiTone;
    icone?: ReactNode;
    variante?: "default" | "compact";
    carregando?: boolean;
    erro?: boolean;
}

export function KpiCard({
    titulo,
    valor,
    detalhe,
    descricao,
    cor,
    aoClicar,
    onClick,
    tone = "neutral",
    icone,
    variante = "default",
    carregando = false,
    erro = false,
}: KpiCardProps) {
    const theme = useTheme();
    const clickHandler = onClick ?? aoClicar;
    const textoDetalhe = detalhe ?? descricao;
    const compacto = variante === "compact";

    const resolvedTone: Exclude<KpiTone, "neutral"> | undefined = erro
        ? "error"
        : tone !== "neutral"
          ? tone
          : cor === "warning"
            ? "warning"
            : cor === "primary"
              ? "primary"
              : undefined;

    const tonePalette = resolvedTone ? theme.palette[resolvedTone] : undefined;

    return (
        <Paper
            variant="outlined"
            onClick={clickHandler}
            role={clickHandler ? "button" : undefined}
            tabIndex={clickHandler ? 0 : undefined}
            onKeyDown={
                clickHandler
                    ? (e) => {
                          if (e.key === "Enter" || e.key === " ") {
                              e.preventDefault();
                              clickHandler();
                          }
                      }
                    : undefined
            }
            sx={{
                p: compacto ? 1.5 : 1.75,
                minWidth: 0,
                height: "100%",
                display: "flex",
                flexDirection: "column",
                justifyContent: "space-between",
                gap: compacto ? 0.75 : 1,
                borderRadius: `${layoutTokens.radius.card}px`,
                borderColor: erro ? "error.main" : "divider",
                bgcolor: "background.paper",
                boxShadow: "none",
                ...(clickHandler
                    ? {
                          cursor: "pointer",
                          transition: "border-color 150ms ease, background-color 150ms ease",
                          "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                          "&:hover": { borderColor: "primary.main", bgcolor: "action.hover" },
                          "&:focus-visible": {
                              outline: `2px solid ${theme.palette.primary.main}`,
                              outlineOffset: 2,
                          },
                      }
                    : {}),
            }}
        >
            <Stack direction="row" sx={{ alignItems: "center", justifyContent: "space-between", gap: 1, minWidth: 0 }}>
                <Typography
                    variant="body2"
                    color="text.secondary"
                    noWrap
                    sx={{
                        fontSize: "12.5px",
                        fontWeight: 600,
                        lineHeight: 1.35,
                        minWidth: 0,
                    }}
                >
                    {titulo}
                </Typography>
                {icone && (
                    <Box
                        aria-hidden="true"
                        sx={{
                            display: "grid",
                            placeItems: "center",
                            flex: "0 0 30px",
                            width: 30,
                            height: 30,
                            borderRadius: `${layoutTokens.radius.button}px`,
                            bgcolor: tonePalette?.light ?? "action.hover",
                            color: tonePalette?.main ?? "text.secondary",
                            "& > svg": { fontSize: 18 },
                        }}
                    >
                        {icone}
                    </Box>
                )}
            </Stack>

            <Box sx={{ minWidth: 0 }}>
                {carregando ? (
                    <Skeleton variant="text" width="68%" height={30} />
                ) : (
                    <Typography
                        noWrap
                        sx={{
                            fontSize: compacto ? { xs: "19px", md: "21px" } : "22px",
                            fontWeight: 700,
                            lineHeight: 1.2,
                            color: erro
                                ? "error.main"
                                : cor === "warning"
                                  ? "warning.main"
                                  : cor === "primary"
                                    ? "primary.main"
                                    : "text.primary",
                            fontVariantNumeric: "tabular-nums",
                        }}
                    >
                        {valor}
                    </Typography>
                )}

                {textoDetalhe && (
                    <Typography
                        variant="caption"
                        color="text.secondary"
                        noWrap
                        sx={{
                            display: "block",
                            mt: 0.5,
                            fontSize: "11.5px",
                            lineHeight: 1.35,
                        }}
                    >
                        {textoDetalhe}
                    </Typography>
                )}
            </Box>
        </Paper>
    );
}

export default KpiCard;
