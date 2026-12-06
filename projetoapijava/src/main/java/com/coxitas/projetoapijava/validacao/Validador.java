package com.coxitas.projetoapijava.validacao;

import com.coxitas.projetoapijava.exception.ValidacaoException;

import java.util.List;

/** Contrato genérico de validação de objetos. */
public interface Validador<T> {

    /** Retorna a lista de erros encontrados (vazia se o objeto for válido). */
    List<String> validar(T objeto);

    default boolean ehValido(T objeto) {
        return validar(objeto).isEmpty();
    }

    /**
     * Valida e lança exceção se houver erros.
     *
     * @param linha número do registro de origem, usado na mensagem de erro
     * @throws ValidacaoException se o objeto for inválido
     */
    default void validarOuLancar(T objeto, long linha) {
        List<String> erros = validar(objeto);
        if (!erros.isEmpty()) {
            throw new ValidacaoException(linha, erros);
        }
    }
}
