import { numeroDecimal } from "../../utils/numeroFormulario";
export type LinhaComposicao = { produtoId: number; nome: string; unidadeEstoque: string; unidade: string; quantidade: string; fator: string; precoCusto?: number; estoqueAtual?: number };
export type FinalidadeComposicao = "kit" | "avulsa";

export function unidadeUn(valor: unknown): boolean {
    return typeof valor === "string" && valor.trim().toUpperCase().replace(/\.$/, "") === "UN";
}

function paraMillesimos(valor: string): bigint | null {
    const partes = /^(\d+)(?:[.,](\d{1,3}))?$/.exec(valor.trim());
    if (!partes) return null;
    try {
        return BigInt(partes[1]) * 1000n + BigInt((partes[2] ?? "").padEnd(3, "0") || "0");
    } catch { return null; }
}

export function consumoPorEquivalencia(equivalencia: unknown): string | null {
    if (typeof equivalencia !== "string" || !/^[1-9]\d{0,8}$/.test(equivalencia.trim())) return null;
    try {
        const unidades = BigInt(equivalencia.trim());
        if (unidades < 2n || 1000n % unidades !== 0n) return null;
        const milessimos = 1000n / unidades;
        return `${milessimos / 1000n}.${(milessimos % 1000n).toString().padStart(3, "0")}`;
    } catch { return null; }
}

export function detectarEquivalenciaAvulsa(linhas: LinhaComposicao[] | null, unidadeProduto: string): number | null {
    if (!unidadeUn(unidadeProduto) || linhas?.length !== 1) return null;
    const linha = linhas[0];
    if (!unidadeUn(linha.unidade) || !unidadeUn(linha.unidadeEstoque) || !/^1(?:[.,]0+)?$/.test(linha.fator.trim())) return null;
    const milessimos = paraMillesimos(linha.quantidade);
    if (milessimos === null || milessimos <= 0n || milessimos >= 1000n || 1000n % milessimos !== 0n) return null;
    const unidades = 1000n / milessimos;
    return unidades >= 2n && unidades <= 100000000n ? Number(unidades) : null;
}

export function prepararComposicao(linhas: LinhaComposicao[]) {
    if (!linhas.length) throw new Error("Inclua ao menos um componente físico no Kit/Combo.");
    const ids = new Set<number>();
    return linhas.map(l => {
        if (ids.has(l.produtoId)) throw new Error("O mesmo componente não pode aparecer duas vezes.");
        ids.add(l.produtoId);
        const quantidade = numeroDecimal(l.quantidade, 3);
        const fator = numeroDecimal(l.fator, 6);
        if (!/^\d+(?:[.,]\d{1,3})?$/.test(l.quantidade) || !/^\d+(?:[.,]\d{1,6})?$/.test(l.fator)
            || quantidade === null || fator === null || quantidade <= 0 || fator <= 0 || !l.unidade.trim()) throw new Error("Informe unidade, quantidade positiva (até 3 casas) e fator positivo (até 6 casas).");
        return { produtoId: l.produtoId, quantidade, fator, unidade: l.unidade.trim().toUpperCase() };
    });
}
