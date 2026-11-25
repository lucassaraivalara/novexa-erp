import axios from "axios";

// Cliente público independente: nunca anexa JWT nem encerra a sessão atual em erro.
const publico = axios.create({ baseURL: ((import.meta.env.VITE_API_URL as string | undefined) ?? "http://localhost:8080").replace(/\/$/, ""), timeout: 15000 });
export const disponibilidadeRecuperacao = async (signal?: AbortSignal) =>
    (await publico.get<{ habilitada: boolean }>("/auth/recuperacao/disponibilidade", { signal })).data.habilitada;
export const solicitarRecuperacao = async (cpf: string, email: string) =>
    (await publico.post<{ mensagem: string }>("/auth/recuperacao/solicitar", { cpf, email })).data.mensagem;
export const confirmarRecuperacao = async (token: string, senha: string) =>
    (await publico.post<{ mensagem: string }>("/auth/recuperacao/confirmar", { token, senha })).data.mensagem;
export function erroRecuperacao(erro: unknown): string {
    if (axios.isAxiosError(erro) && erro.response?.status === 429) return "Aguarde antes de tentar novamente.";
    if (axios.isAxiosError(erro) && erro.response?.status === 400) return "Link inválido ou expirado, ou senha fora dos requisitos. Confira os dados ou solicite outro link.";
    return "Não foi possível concluir. Tente novamente; seus dados foram preservados.";
}
