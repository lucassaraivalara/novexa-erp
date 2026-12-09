import { Box, Stack, Typography } from "@mui/material";
import { useId } from "react";

interface NovexaSymbolProps {
    size?: number;
    decorative?: boolean;
}

/**
 * Símbolo geométrico original "N" da marca Novexa (polígono de 10 vértices com gradiente verde-petróleo).
 */
export function NovexaSymbol({ size = 34, decorative = false }: NovexaSymbolProps) {
    const gradientId = useId();

    return (
        <Box
            component="svg"
            viewBox="0 0 100 100"
            width={size}
            height={size}
            role={decorative ? undefined : "img"}
            aria-label={decorative ? undefined : "Símbolo N Novexa"}
            aria-hidden={decorative ? "true" : undefined}
            sx={{
                display: "block",
                flex: `0 0 ${size}px`,
                width: size,
                height: size,
            }}
        >
            <defs>
                <linearGradient id={gradientId} x1="0%" y1="0%" x2="100%" y2="100%">
                    <stop offset="0%" stopColor="#6DE4D3" />
                    <stop offset="80%" stopColor="#18AA80" />
                </linearGradient>
            </defs>
            <polygon
                points="0,0 25,0 75,63 75,0 100,0 100,100 75,100 25,37 25,100 0,100"
                fill={`url(#${gradientId})`}
            />
        </Box>
    );
}

interface NovexaBrandProps {
    tone?: "dark" | "light";
    subtitle?: string;
    symbolSize?: number;
    compact?: boolean;
}

export function NovexaBrand({
    tone = "light",
    subtitle = "ERP & PDV",
    symbolSize = 36,
    compact = false,
}: NovexaBrandProps) {
    const onDark = tone === "dark";

    return (
        <Stack direction="row" spacing={compact ? 1.25 : 1.5} sx={{ alignItems: "center", minWidth: 0 }}>
            <NovexaSymbol size={symbolSize} />
            <Box sx={{ minWidth: 0 }}>
                <Typography
                    component="span"
                    translate="no"
                    sx={{
                        display: "block",
                        fontSize: compact ? "16px" : "20px",
                        fontWeight: 800,
                        lineHeight: 1.1,
                        letterSpacing: "0.01em",
                        color: onDark ? "#F8FAFC" : "text.primary",
                    }}
                >
                    NOVEXA
                </Typography>
                <Typography
                    component="span"
                    sx={{
                        display: "block",
                        mt: compact ? 0.125 : 0.25,
                        fontSize: compact ? "10.5px" : "11px",
                        fontWeight: 600,
                        lineHeight: 1.2,
                        color: onDark ? "#7CE0CA" : "primary.main",
                    }}
                >
                    {subtitle}
                </Typography>
            </Box>
        </Stack>
    );
}
