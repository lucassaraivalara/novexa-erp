package br.com.novexa.erp.exception;

public class FalhaArmazenamentoException extends RuntimeException {
    public FalhaArmazenamentoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
