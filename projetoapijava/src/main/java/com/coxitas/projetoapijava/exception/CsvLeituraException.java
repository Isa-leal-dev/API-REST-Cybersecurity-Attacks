package com.coxitas.projetoapijava.exception;

/** Erro ao abrir ou ler o arquivo CSV (arquivo inexistente, cabeçalho inválido, I/O...). */
public class CsvLeituraException extends ImportacaoException {

    public CsvLeituraException(String mensagem, Throwable causa) {
        super(mensagem, 0, causa);
    }

    public CsvLeituraException(String mensagem) {
        super(mensagem, 0);
    }
}
