package com.coxitas.projetoapijava.exception;

/**
 * Base abstrata para todos os erros do processo de importação do CSV.
 * Não pode ser instanciada diretamente: use uma das subclasses específicas.
 */
public abstract class ImportacaoException extends RuntimeException {

    private final long linha;

    protected ImportacaoException(String mensagem, long linha, Throwable causa) {
        super(mensagem, causa);
        this.linha = linha;
    }

    protected ImportacaoException(String mensagem, long linha) {
        this(mensagem, linha, null);
    }

    /** Número do registro no CSV (1 = primeiro registro após o cabeçalho); 0 quando não se aplica. */
    public long getLinha() {
        return linha;
    }
}
