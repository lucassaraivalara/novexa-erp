import { semanticPalettes, visualTokens } from "./tokens";

const d = semanticPalettes.dark;

// Alias retrocompatível para consumidores legados (AppTable, PdvActionButton, Vendas).
export const darkTokens = {
    canvas: d.bg.canvas,
    rail: d.bg.sidebar,
    sidebar: d.bg.sidebar,
    header: d.bg.header,
    surface: d.bg.surface,
    elevated: d.bg.elevated,
    input: d.bg.input,
    tableHead: d.bg.tableHead,
    border: d.border.subtle,
    borderStrong: d.border.strong,
    text: d.text.primary,
    secondary: d.text.secondary,
    disabled: d.text.disabled,
    hover: d.action.hover,
    selected: d.action.selected,
    selectedHover: d.action.selectedHover,
    teal: d.primary.main,
    tealHover: d.primary.dark,
    tealSurface: d.primary.light,
    onTeal: d.primary.contrastText,
    blue: d.info.main,
    blueSurface: d.info.light,
    purple: "#C8ABF8",
    success: d.success.main,
    successSurface: d.success.light,
    warning: d.warning.main,
    warningSurface: d.warning.light,
    error: d.error.main,
    errorSurface: d.error.light,
    disabledSurface: d.bg.disabled,
    shadow: "none",
    elevatedShadow: visualTokens.shadow.elevatedDark,
    backdrop: d.action.backdrop,
} as const;

export const pdvTokens = {
    light: {
        canvas: "#E9EEF3", commands: "#E2E8F0", border: "#CBD5E1", header: "#202C3A",
        headerText: "#FFFFFF", headerMuted: "#AAB8C8", operator: "#D4DDE7", accent: "#4ADE80",
        exit: "#FCA5A5", disabled: "#8997A7", title: "#0B6E5B", rows: "#F1F4F7",
        tableHead: "#DEE6ED", tableHeadText: "#475569", row: "#FFFFFF", alternate: "#F8FAFC",
        selected: "#EFF6FF", selectedHover: "#DBEAFE", blue: "#2563EB", blueHover: "#1D4ED8",
        removeSurface: "#FEE2E2", remove: "#DC2626", addSurface: "#DCFCE7", add: "#16A34A",
        purple: "#7C3AED", total: "#14532D", shadow: "0 8px 20px #202C3A20",
    },
    dark: {
        canvas: darkTokens.canvas, commands: darkTokens.sidebar, border: darkTokens.border, header: darkTokens.header,
        headerText: darkTokens.text, headerMuted: darkTokens.secondary, operator: darkTokens.secondary, accent: darkTokens.teal,
        exit: darkTokens.error, disabled: darkTokens.disabled, title: darkTokens.teal, rows: darkTokens.input,
        tableHead: darkTokens.tableHead, tableHeadText: darkTokens.secondary, row: darkTokens.surface, alternate: darkTokens.header,
        selected: darkTokens.blueSurface, selectedHover: darkTokens.hover, blue: "#2563EB", blueHover: "#1D4ED8",
        removeSurface: darkTokens.errorSurface, remove: darkTokens.error, addSurface: darkTokens.successSurface, add: darkTokens.success,
        purple: darkTokens.purple, total: darkTokens.success, shadow: darkTokens.elevatedShadow,
    },
} as const;
