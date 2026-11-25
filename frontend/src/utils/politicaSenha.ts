export const orientacaoSenha = "Use pelo menos 15 caracteres e no máximo 72 bytes (caracteres acentuados podem ocupar mais de um byte).";
export function novaSenhaValida(senha: string): boolean {
    return !!senha.trim() && Array.from(senha).length >= 15 && new TextEncoder().encode(senha).length <= 72;
}
