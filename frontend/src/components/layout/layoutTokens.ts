import { densityTokens, typographyTokens, visualTokens } from "../../theme/tokens";

// Apenas métricas dimensionais e chaves semânticas puras (sem capturar cores estáticas de um tema).
export const layoutTokens = {
    sidebar: {
        expandida: 244,
        recolhida: 64,
        largura: { xs: 0, sm: 244 },
        faixaIcones: 64,
        colunaPrincipal: 244,
        colunaSecundaria: 244,
        alturaItemMenu: 38,
        tamanhoIconeMenu: 20,
        paddingX: { xs: 1, sm: 1.25 },
    },
    header: {
        altura: 52,
        paddingX: { xs: 1.5, sm: 2, md: 2.5 },
    },
    mobileBottomNav: {
        altura: 56,
    },
    conteudo: {
        padding: { xs: 1.5, sm: 2, md: 2.5 },
        maxWidth: 1440,
    },
    radius: {
        card: visualTokens.radius.surface,
        button: visualTokens.radius.control,
        field: visualTokens.radius.control,
        dialog: visualTokens.radius.dialog,
        badge: visualTokens.radius.pill,
    },
    spacing: {
        xs: 0.5,
        sm: 1,
        md: 1.5,
        lg: 2,
        xl: 2.5,
        xxl: 3,
    },
    shadows: {
        card: visualTokens.shadow.surface,
        cardHover: visualTokens.shadow.surface,
        elevated: visualTokens.shadow.elevated,
        dialog: visualTokens.shadow.elevated,
        button: "none",
    },
    typography: {
        pageTitle: typographyTokens.pageTitle,
        pageSubtitle: typographyTokens.body,
        sectionTitle: typographyTokens.sectionTitle,
        body: typographyTokens.body,
        caption: typographyTokens.caption,
    },
    table: {
        // Chaves semânticas MUI resolvidas dinamicamente pelo tema ativo (claro ou escuro).
        headerBg: "background.default",
        rowHeight: densityTokens.comfortable.tableRowHeight,
        cellPadding: densityTokens.comfortable.cellPadding,
        cellPaddingCompact: densityTokens.compact.cellPadding,
        borderColor: "divider",
    },
    form: {
        fieldGap: 1.5,
        sectionGap: 2,
        columnGap: 2,
    },
} as const;

export type LayoutTokens = typeof layoutTokens;
