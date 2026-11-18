package com.coxitas.projetoapijava.api.erro;

import org.springframework.http.HttpStatus;

/** HTTP 400 — parâmetros ou dados inválidos. */
public class RequisicaoInvalidaException extends ApiException {

    public RequisicaoInvalidaException(String chave, Object... argumentos) {
        super(HttpStatus.BAD_REQUEST, chave, argumentos);
    }
}
