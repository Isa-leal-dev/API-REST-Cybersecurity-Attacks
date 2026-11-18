package com.coxitas.projetoapijava.model.enums;

import java.util.Arrays;

/**
 * Contrato para enums cujos valores vêm de uma coluna do CSV.
 * Cada constante conhece o texto exato que aparece no arquivo.
 */
public interface ValorCsv {

    String getValorCsv();

    /**
     * Converte o texto do CSV para a constante correspondente do enum (sem diferenciar maiúsculas).
     *
     * @throws IllegalArgumentException se o valor não corresponder a nenhuma constante
     */
    static <E extends Enum<E> & ValorCsv> E deValorCsv(Class<E> tipo, String valor) {
        return Arrays.stream(tipo.getEnumConstants())
                .filter(c -> c.getValorCsv().equalsIgnoreCase(valor))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Valor '" + valor + "' inválido para " + tipo.getSimpleName()
                                + ". Esperado um de: " + Arrays.stream(tipo.getEnumConstants()).map(ValorCsv::getValorCsv).toList()));
    }
}
