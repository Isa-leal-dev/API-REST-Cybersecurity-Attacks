package com.coxitas.projetoapijava.exception;

/** Registro válido que não pôde ser gravado no banco (ex.: valor maior que o tamanho da coluna). */
public class PersistenciaException extends ImportacaoException {

    public PersistenciaException(long linha, Throwable causa) {
        super("Registro " + linha + ": falha ao gravar no banco (" + causaRaiz(causa).getMessage() + ")", linha, causa);
    }

    private static Throwable causaRaiz(Throwable t) {
        Throwable atual = t;
        while (atual.getCause() != null && atual.getCause() != atual) {
            atual = atual.getCause();
        }
        return atual;
    }
}
