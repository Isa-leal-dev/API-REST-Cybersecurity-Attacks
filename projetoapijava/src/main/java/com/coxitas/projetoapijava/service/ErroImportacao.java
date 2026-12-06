package com.coxitas.projetoapijava.service;

import com.coxitas.projetoapijava.exception.ConversaoException;
import com.coxitas.projetoapijava.exception.ImportacaoException;

/**
 * Um registro do CSV que foi rejeitado e o motivo (uma linha do relatório de erros).
 *
 * @param registro número do registro no CSV (1 = primeiro após o cabeçalho)
 * @param tipo     tipo do erro (nome da exceção)
 * @param coluna   coluna com problema, quando conhecida
 * @param valor    valor recebido, quando conhecido
 * @param mensagem descrição do erro
 */
public record ErroImportacao(long registro, String tipo, String coluna, String valor, String mensagem) {

    public static ErroImportacao de(ImportacaoException e) {
        String coluna = null;
        String valor = null;
        if (e instanceof ConversaoException c) {
            coluna = c.getColuna();
            valor = c.getValor();
        }
        return new ErroImportacao(e.getLinha(), e.getClass().getSimpleName(), coluna, valor, e.getMessage());
    }
}
