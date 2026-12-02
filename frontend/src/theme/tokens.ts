export type NovexaPaletteMode = "light" | "dark";

export const visualTokens = {
    radius: {
        control: 6,
        surface: 8,
        dialog: 10,
        pill: 999,
    },
    shadow: {
        surface: "none",
        elevated: "0 8px 24px rgba(15, 23, 42, .10)",
        elevatedDark: "0 12px 30px rgba(3, 10, 20, .34)",
    },
    numeric: {
        fontVariantNumeric: "tabular-nums",
    },
} as const;

export const typographyTokens = {
    fontFamily: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, system-ui, sans-serif',
    displayPdv: "36px",
    pageTitle: { xs: "22px", md: "24px" },
    kpiValue: "22px",
    sectionTitle: "17px",
    subtitle: "14px",
    body: "14px",
    tableHead: "12.5px",
    caption: "12px",
} as const;

export const densityTokens = {
    comfortable: {
        tableRowHeight: 46,
        tableHeadHeight: 42,
        cellPadding: "10px 14px",
        inputHeight: 40,
    },
    compact: {
        tableRowHeight: 40,
        tableHeadHeight: 38,
        cellPadding: "8px 12px",
        inputHeight: 36,
    },
} as const;

export const semanticPalettes = {
    light: {
        bg: {
            canvas: "#F5F7F9",
            surface: "#FFFFFF",
            subtle: "#EEF2F6",
            elevated: "#FFFFFF",
            input: "#FFFFFF",
            tableHead: "#F1F5F9",
            sidebar: "#0F1D2E",
            sidebarHover: "#192A3E",
            sidebarGroupOpen: "#132336",
            sidebarActiveParent: "#152F38",
            sidebarSelected: "#16393A",
            sidebarSelectedHover: "#1D4849",
            header: "#FFFFFF",
            disabled: "#F1F5F9",
        },
        sidebarText: {
            primary: "#F1F5F9",
            secondary: "#B8C7D9",
            submenu: "#A0B3C9",
            muted: "#7D93AC",
            accent: "#5EEAD4",
            guide: "#253A52",
            border: "rgba(148, 163, 184, .18)",
        },
        border: {
            subtle: "#DFE5EC",
            control: "#C5D0DC",
            strong: "#94A3B8",
        },
        text: {
            primary: "#0F172A",
            secondary: "#475569",
            disabled: "#64748B",
        },
        primary: {
            main: "#0B6E5B",
            dark: "#085747",
            light: "#E6F4F0",
            contrastText: "#FFFFFF",
        },
        secondary: {
            main: "#1E293B",
            dark: "#0F172A",
            light: "#EEF2F6",
            contrastText: "#FFFFFF",
        },
        success: {
            main: "#157347",
            dark: "#0F5A36",
            light: "#E7F6EE",
            contrastText: "#FFFFFF",
        },
        warning: {
            main: "#B45309",
            dark: "#92400E",
            light: "#FEF3E1",
            contrastText: "#FFFFFF",
        },
        error: {
            main: "#C62828",
            dark: "#9B1C1C",
            light: "#FDECEC",
            contrastText: "#FFFFFF",
        },
        info: {
            main: "#2558C9",
            dark: "#1D449E",
            light: "#EBF1FE",
            contrastText: "#FFFFFF",
        },
        action: {
            hover: "rgba(15, 23, 42, .04)",
            selected: "#E6F4F0",
            selectedHover: "#D6ECE6",
            backdrop: "rgba(15, 23, 42, .45)",
        },
    },
    dark: {
        bg: {
            canvas: "#0C1524",
            surface: "#152236",
            subtle: "#1C2C42",
            elevated: "#1F3149",
            input: "#101D30",
            tableHead: "#1C2C42",
            sidebar: "#0E1A2B",
            sidebarHover: "#18283E",
            sidebarGroupOpen: "#122136",
            sidebarActiveParent: "#142C36",
            sidebarSelected: "#153738",
            sidebarSelectedHover: "#1C4647",
            header: "#152236",
            disabled: "#1E2D42",
        },
        sidebarText: {
            primary: "#E8EFF7",
            secondary: "#A7B8CC",
            submenu: "#94A8BF",
            muted: "#7288A1",
            accent: "#4DD0B5",
            guide: "#243850",
            border: "#243750",
        },
        border: {
            subtle: "#2B3E57",
            control: "#4A627D",
            strong: "#66809E",
        },
        text: {
            primary: "#E8EFF7",
            secondary: "#A7B8CC",
            disabled: "#8EA3BA",
        },
        primary: {
            main: "#4DD0B5",
            dark: "#36B89E",
            light: "#143B37",
            contrastText: "#07241F",
        },
        secondary: {
            main: "#A7B8CC",
            dark: "#8EA3BA",
            light: "#1C2C42",
            contrastText: "#0C1524",
        },
        success: {
            main: "#6AD49F",
            dark: "#4CC288",
            light: "#16382E",
            contrastText: "#082419",
        },
        warning: {
            main: "#F0B96B",
            dark: "#E2A249",
            light: "#3E311E",
            contrastText: "#211504",
        },
        error: {
            main: "#F48C94",
            dark: "#E76E78",
            light: "#42252F",
            contrastText: "#26090D",
        },
        info: {
            main: "#84B6F7",
            dark: "#639DF0",
            light: "#1B3350",
            contrastText: "#071A33",
        },
        action: {
            hover: "#243750",
            selected: "#18423D",
            selectedHover: "#20524B",
            backdrop: "rgba(4, 10, 20, .70)",
        },
    },
} as const;

export function obterTokensSemanticos(mode: NovexaPaletteMode) {
    return semanticPalettes[mode];
}
