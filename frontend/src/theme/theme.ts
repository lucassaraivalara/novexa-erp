import { ptBR } from "@mui/material/locale";
import { createTheme, type PaletteMode } from "@mui/material/styles";
import { semanticPalettes, typographyTokens, visualTokens } from "./tokens";

export { visualTokens };

export function createNovexaTheme(mode: PaletteMode = "light") {
    const dark = mode === "dark";
    const p = semanticPalettes[mode];
    const elevatedShadow = dark ? visualTokens.shadow.elevatedDark : visualTokens.shadow.elevated;

    return createTheme(
        {
            palette: {
                mode,
                primary: { ...p.primary },
                secondary: { ...p.secondary },
                background: { default: p.bg.canvas, paper: p.bg.surface },
                text: { ...p.text },
                divider: p.border.subtle,
                success: { ...p.success },
                warning: { ...p.warning },
                error: { ...p.error },
                info: { ...p.info },
                action: {
                    active: p.text.secondary,
                    hover: p.action.hover,
                    selected: p.action.selected,
                    disabled: p.text.disabled,
                    disabledBackground: p.bg.disabled,
                },
            },
            typography: {
                fontFamily: typographyTokens.fontFamily,
                allVariants: { letterSpacing: 0 },
                h1: { fontSize: "24px", fontWeight: 700, lineHeight: 1.25 },
                h2: { fontSize: "20px", fontWeight: 700, lineHeight: 1.25 },
                h3: { fontSize: "18px", fontWeight: 700, lineHeight: 1.3 },
                h4: { fontSize: "24px", fontWeight: 700, lineHeight: 1.25 },
                h5: { fontSize: "18px", fontWeight: 600, lineHeight: 1.3 },
                h6: { fontSize: typographyTokens.sectionTitle, fontWeight: 600, lineHeight: 1.3 },
                subtitle1: { fontSize: "15px", fontWeight: 600, lineHeight: 1.4 },
                subtitle2: { fontSize: typographyTokens.subtitle, fontWeight: 600, lineHeight: 1.4 },
                body1: { fontSize: typographyTokens.body, lineHeight: 1.45 },
                body2: { fontSize: typographyTokens.body, lineHeight: 1.45 },
                caption: { fontSize: typographyTokens.caption, lineHeight: 1.4 },
                overline: { fontSize: "12px", fontWeight: 600, textTransform: "none", lineHeight: 1.35 },
            },
            shape: { borderRadius: visualTokens.radius.control },
            components: {
                MuiCssBaseline: {
                    styleOverrides: (theme) => ({
                        html: { colorScheme: mode },
                        body: {
                            backgroundColor: theme.palette.background.default,
                            color: theme.palette.text.primary,
                            fontFamily: theme.typography.fontFamily,
                            colorScheme: mode,
                        },
                        "a:focus-visible, button:focus-visible, input:focus-visible, select:focus-visible, textarea:focus-visible, [tabindex]:focus-visible": {
                            outline: `2px solid ${theme.palette.primary.main}`,
                            outlineOffset: 2,
                        },
                    }),
                },
                MuiPaper: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            borderRadius: visualTokens.radius.surface,
                            borderColor: theme.palette.divider,
                            backgroundImage: "none",
                        }),
                        elevation: {
                            boxShadow: elevatedShadow,
                            backgroundColor: p.bg.elevated,
                        },
                        elevation0: { boxShadow: "none" },
                        elevation1: ({ theme }) => ({
                            border: `1px solid ${theme.palette.divider}`,
                            boxShadow: "none",
                        }),
                        outlined: {
                            borderWidth: 1,
                            borderColor: p.border.subtle,
                            boxShadow: "none",
                        },
                    },
                },
                MuiCard: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            border: `1px solid ${theme.palette.divider}`,
                            borderRadius: visualTokens.radius.surface,
                            boxShadow: "none",
                        }),
                    },
                },
                MuiButton: {
                    styleOverrides: {
                        root: {
                            textTransform: "none",
                            fontWeight: 600,
                            borderRadius: visualTokens.radius.control,
                            minHeight: 38,
                            padding: "7px 14px",
                            transition: "background-color 150ms ease, border-color 150ms ease, color 150ms ease",
                            "@media (pointer: coarse)": { minHeight: 44 },
                            "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                            "&.Mui-disabled": {
                                color: p.text.disabled,
                                backgroundColor: p.bg.disabled,
                            },
                        },
                        contained: {
                            boxShadow: "none",
                            "&:hover, &:active": { boxShadow: "none" },
                        },
                        outlined: ({ theme, ownerState }) => ({
                            borderRadius: visualTokens.radius.control,
                            ...(ownerState.color === "primary" || ownerState.color === "inherit"
                                ? {
                                      borderColor: p.border.control,
                                      color: theme.palette.text.primary,
                                      "&:hover": {
                                          borderColor: p.border.strong,
                                          backgroundColor: theme.palette.action.hover,
                                      },
                                  }
                                : {}),
                        }),
                        text: {
                            borderRadius: visualTokens.radius.control,
                        },
                        sizeSmall: {
                            minHeight: 34,
                            padding: "5px 12px",
                            fontSize: "13px",
                            "@media (pointer: coarse)": { minHeight: 40 },
                        },
                    },
                },
                MuiIconButton: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            borderRadius: visualTokens.radius.control,
                            transition: "background-color 150ms ease, color 150ms ease",
                            "@media (prefers-reduced-motion: reduce)": { transition: "none" },
                            "&:hover": { backgroundColor: theme.palette.action.hover },
                            "&.Mui-focusVisible": {
                                outline: `2px solid ${theme.palette.primary.main}`,
                                outlineOffset: 2,
                            },
                        }),
                        sizeSmall: {
                            width: 36,
                            height: 36,
                            padding: 6,
                            fontSize: "18px",
                            "@media (pointer: coarse)": { width: 44, height: 44 },
                        },
                    },
                },
                MuiOutlinedInput: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            borderRadius: visualTokens.radius.control,
                            backgroundColor: p.bg.input,
                            "& input::placeholder, & textarea::placeholder": {
                                color: p.text.secondary,
                                opacity: dark ? 1 : 0.72,
                            },
                            "&.Mui-disabled": {
                                backgroundColor: p.bg.disabled,
                            },
                            "& .MuiInputBase-input.Mui-disabled": {
                                WebkitTextFillColor: p.text.disabled,
                                opacity: 1,
                            },
                            "&:hover .MuiOutlinedInput-notchedOutline": {
                                borderColor: p.border.strong,
                            },
                            "&.Mui-focused .MuiOutlinedInput-notchedOutline": {
                                borderColor: theme.palette.primary.main,
                                borderWidth: 2,
                            },
                            "&.Mui-error .MuiOutlinedInput-notchedOutline": {
                                borderColor: theme.palette.error.main,
                            },
                            "&.Mui-disabled .MuiOutlinedInput-notchedOutline": {
                                borderColor: p.border.subtle,
                            },
                        }),
                        notchedOutline: {
                            borderColor: p.border.control,
                        },
                    },
                },
                MuiInputLabel: {
                    styleOverrides: {
                        root: {
                            color: p.text.secondary,
                            "&.Mui-disabled": { color: p.text.disabled },
                        },
                    },
                },
                MuiFormHelperText: {
                    styleOverrides: {
                        root: {
                            color: p.text.secondary,
                            "&.Mui-error": { color: p.error.main },
                            "&.Mui-disabled": { color: p.text.disabled },
                        },
                    },
                },
                MuiTableCell: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            borderColor: theme.palette.divider,
                            padding: "10px 14px",
                            fontSize: "14px",
                            lineHeight: 1.4,
                        }),
                        head: ({ theme }) => ({
                            fontWeight: 600,
                            fontSize: typographyTokens.tableHead,
                            color: theme.palette.text.secondary,
                            backgroundColor: p.bg.tableHead,
                            textTransform: "none",
                            letterSpacing: 0,
                        }),
                    },
                },
                MuiTableRow: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            "&.MuiTableRow-hover:hover": { backgroundColor: theme.palette.action.hover },
                            "&.Mui-selected": { backgroundColor: p.action.selected },
                            "&.Mui-selected:hover": { backgroundColor: p.action.selectedHover },
                        }),
                    },
                },
                MuiTablePagination: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            color: theme.palette.text.secondary,
                            fontSize: theme.typography.body2.fontSize,
                        }),
                        toolbar: { minHeight: 48, paddingLeft: 16, paddingRight: 8 },
                        selectLabel: { fontSize: "13px" },
                        displayedRows: { fontSize: "13px", ...visualTokens.numeric },
                    },
                },
                MuiDialog: {
                    styleOverrides: {
                        paper: {
                            borderRadius: visualTokens.radius.dialog,
                            boxShadow: elevatedShadow,
                            border: `1px solid ${p.border.subtle}`,
                            backgroundColor: p.bg.elevated,
                        },
                    },
                },
                MuiDialogTitle: { styleOverrides: { root: { padding: "18px 24px 8px", fontSize: "18px", fontWeight: 600 } } },
                MuiDialogContent: { styleOverrides: { root: { padding: "16px 24px" } } },
                MuiDialogActions: { styleOverrides: { root: { padding: "12px 24px 18px", gap: 8 } } },
                MuiDrawer: {
                    styleOverrides: {
                        paper: {
                            backgroundColor: p.bg.elevated,
                            borderColor: p.border.subtle,
                            backgroundImage: "none",
                        },
                    },
                },
                MuiMenu: {
                    styleOverrides: {
                        paper: {
                            backgroundColor: p.bg.elevated,
                            border: `1px solid ${p.border.subtle}`,
                            boxShadow: elevatedShadow,
                            borderRadius: visualTokens.radius.surface,
                        },
                    },
                },
                MuiPopover: {
                    styleOverrides: {
                        paper: {
                            backgroundColor: p.bg.elevated,
                            border: `1px solid ${p.border.subtle}`,
                            boxShadow: elevatedShadow,
                            borderRadius: visualTokens.radius.surface,
                        },
                    },
                },
                MuiAutocomplete: {
                    styleOverrides: {
                        paper: {
                            backgroundColor: p.bg.elevated,
                            border: `1px solid ${p.border.subtle}`,
                            boxShadow: elevatedShadow,
                        },
                        option: {
                            '&[aria-selected="true"]': { backgroundColor: `${p.action.selected} !important` },
                            "&.Mui-focused": { backgroundColor: `${p.action.hover} !important` },
                        },
                    },
                },
                MuiAlert: {
                    styleOverrides: {
                        root: ({ ownerState, theme }) => {
                            const cor = theme.palette[ownerState.severity ?? "info"];
                            return ownerState.variant === "standard"
                                ? {
                                      backgroundColor: cor.light,
                                      color: dark ? cor.main : cor.dark,
                                      border: `1px solid ${theme.palette.divider}`,
                                      borderRadius: visualTokens.radius.surface,
                                  }
                                : { borderRadius: visualTokens.radius.surface };
                        },
                    },
                },
                MuiBackdrop: {
                    styleOverrides: {
                        root: { backgroundColor: p.action.backdrop },
                    },
                },
                MuiChip: {
                    styleOverrides: {
                        root: { height: 24, borderRadius: visualTokens.radius.pill, fontWeight: 500, fontSize: "12px" },
                        sizeSmall: { height: 22, fontSize: "12px" },
                        outlined: ({ theme, ownerState }) => {
                            const color = ownerState.color;
                            return color && color !== "default"
                                ? {
                                      borderColor: "transparent",
                                      backgroundColor: theme.palette[color].light,
                                      color: dark ? theme.palette[color].main : theme.palette[color].dark,
                                  }
                                : {};
                        },
                    },
                },
                MuiTooltip: {
                    styleOverrides: {
                        tooltip: ({ theme }) => ({
                            backgroundColor: theme.palette.text.primary,
                            color: theme.palette.background.paper,
                            fontSize: "12px",
                            lineHeight: 1.4,
                            borderRadius: visualTokens.radius.control,
                            boxShadow: elevatedShadow,
                        }),
                        arrow: ({ theme }) => ({ color: theme.palette.text.primary }),
                    },
                },
                MuiTabs: {
                    styleOverrides: {
                        root: { minHeight: 42 },
                        indicator: ({ theme }) => ({ height: 2.5, borderRadius: 2, backgroundColor: theme.palette.primary.main }),
                        scrollButtons: { width: 32 },
                    },
                },
                MuiTab: {
                    styleOverrides: {
                        root: ({ theme }) => ({
                            textTransform: "none",
                            fontWeight: 600,
                            fontSize: "14px",
                            minHeight: 42,
                            color: theme.palette.text.secondary,
                            "&.Mui-selected": { color: theme.palette.text.primary },
                        }),
                    },
                },
                MuiToggleButton: {
                    styleOverrides: {
                        root: {
                            borderColor: p.border.control,
                            color: p.text.secondary,
                            textTransform: "none",
                            "&.Mui-selected": {
                                backgroundColor: p.action.selected,
                                color: p.primary.main,
                            },
                            "&.Mui-selected:hover": {
                                backgroundColor: p.action.selectedHover,
                            },
                        },
                    },
                },
            },
        },
        ptBR
    );
}

const theme = createNovexaTheme("light");

export default theme;
