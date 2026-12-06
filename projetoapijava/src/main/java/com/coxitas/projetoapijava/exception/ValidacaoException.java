package com.coxitas.projetoapijava.exception;

import java.util.List;

/** Objeto convertido com sucesso, mas que viola alguma regra de negócio. */
public class ValidacaoException extends ImportacaoException {

    private final List<String> erros;

    public ValidacaoException(long linha, List<String> erros) {
        super("Registro " + linha + ": " + String.join("; ", erros), linha);
        this.erros = List.copyOf(erros);
    }

    public List<String> getErros() {
        return erros;
    }
}
