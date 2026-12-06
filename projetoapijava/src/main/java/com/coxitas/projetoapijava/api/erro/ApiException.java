package com.coxitas.projetoapijava.api.erro;

import org.springframework.http.HttpStatus;

/**
 * Erro de negócio da API. Carrega o status HTTP e a CHAVE da mensagem (messages.properties),
 * que é traduzida no idioma da requisição pelo {@link ApiExceptionHandler}.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String chave;
    private final transient Object[] argumentos;

    protected ApiException(HttpStatus status, String chave, Object... argumentos) {
        super(chave);
        this.status = status;
        this.chave = chave;
        // números viram texto para o MessageFormat não aplicar separador de milhar (ex.: id 1234 → "1.234")
        this.argumentos = java.util.Arrays.stream(argumentos)
                .map(a -> a instanceof Number ? String.valueOf(a) : a)
                .toArray();
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getChave() {
        return chave;
    }

    public Object[] getArgumentos() {
        return argumentos;
    }
}
