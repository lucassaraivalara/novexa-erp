package br.com.novexa.erp.security.recovery;

public interface EntregaRecuperacao {
    void enviar(String destinatario, String link);
}
