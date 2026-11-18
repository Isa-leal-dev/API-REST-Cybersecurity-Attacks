package com.coxitas.projetoapijava.api.erro;

import org.springframework.http.HttpStatus;

/** HTTP 409 — a operação conflita com o estado atual (ex.: registro duplicado). */
public class ConflitoException extends ApiException {

    public ConflitoException(String chave, Object... argumentos) {
        super(HttpStatus.CONFLICT, chave, argumentos);
    }
}
