package com.coxitas.projetoapijava.api.erro;

import org.springframework.http.HttpStatus;

/** HTTP 404 — o recurso pedido não existe (ou foi excluído logicamente). */
public class RecursoNaoEncontradoException extends ApiException {

    public RecursoNaoEncontradoException(String chave, Object... argumentos) {
        super(HttpStatus.NOT_FOUND, chave, argumentos);
    }
}
