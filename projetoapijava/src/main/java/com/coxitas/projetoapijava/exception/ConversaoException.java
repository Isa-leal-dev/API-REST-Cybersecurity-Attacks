package com.coxitas.projetoapijava.exception;

/** Erro ao converter o texto de uma coluna para o tipo Java (número, data, enum...). */
public class ConversaoException extends ImportacaoException {

    private final String coluna;
    private final String valor;

    public ConversaoException(long linha, String coluna, String valor, Throwable causa) {
        super("Registro " + linha + ": valor '" + valor + "' inválido na coluna '" + coluna + "'"
                + (causa != null && causa.getMessage() != null ? " (" + causa.getMessage() + ")" : ""),
                linha, causa);
        this.coluna = coluna;
        this.valor = valor;
    }

    public String getColuna() {
        return coluna;
    }

    public String getValor() {
        return valor;
    }
}
