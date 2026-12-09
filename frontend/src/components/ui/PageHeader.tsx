import { Box, Stack, Typography } from "@mui/material";
import type { ReactNode } from "react";
import type { SxProps, Theme } from "@mui/system";
import { layoutTokens } from "../layout/layoutTokens";

interface PageHeaderProps {
    titulo: string;
    descricao?: string;
    badge?: ReactNode;
    acaoPrincipal?: ReactNode;
    acoesSecundarias?: ReactNode;
    children?: ReactNode;
    sx?: SxProps<Theme>;
}

export default function PageHeader({
    titulo,
    descricao,
    badge,
    acaoPrincipal,
    acoesSecundarias,
    children,
    sx,
}: PageHeaderProps) {
    return (
        <Stack
            sx={[
                {
                    flexDirection: { xs: "column", md: "row" },
                    justifyContent: "space-between",
                    alignItems: { xs: "flex-start", md: "center" },
                    gap: layoutTokens.spacing.md,
                    flexWrap: "wrap",
                },
                ...(Array.isArray(sx) ? sx : sx ? [sx] : []),
            ]}
        >
            <Stack sx={{ gap: layoutTokens.spacing.xs, minWidth: 0 }}>
                <Stack direction="row" spacing={1.25} sx={{ alignItems: "center", flexWrap: "wrap", minWidth: 0 }}>
                    <Typography
                        variant="h1"
                        component="h1"
                        sx={{
                            fontSize: layoutTokens.typography.pageTitle,
                            fontWeight: 700,
                            color: "text.primary",
                            lineHeight: 1.25,
                        }}
                    >
                        {titulo}
                    </Typography>
                    {badge}
                </Stack>
                {descricao && (
                    <Typography
                        color="text.secondary"
                        sx={{
                            fontSize: layoutTokens.typography.pageSubtitle,
                            lineHeight: 1.45,
                            fontWeight: 400,
                        }}
                    >
                        {descricao}
                    </Typography>
                )}
            </Stack>

            {(acoesSecundarias || acaoPrincipal) && (
                <Box sx={{ display: "flex", gap: layoutTokens.spacing.sm, flexWrap: "wrap", alignItems: "center" }}>
                    {acoesSecundarias}
                    {acaoPrincipal}
                </Box>
            )}

            {children}
        </Stack>
    );
}
