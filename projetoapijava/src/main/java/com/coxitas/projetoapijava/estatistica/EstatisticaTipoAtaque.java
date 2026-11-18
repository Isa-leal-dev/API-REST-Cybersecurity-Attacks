package com.coxitas.projetoapijava.estatistica;

import com.coxitas.projetoapijava.model.enums.TipoAtaque;

/**
 * Estatísticas de um tipo de ataque.
 *
 * @param tipoAtaque       tipo
 * @param total            quantidade de ataques
 * @param percentual       participação no total filtrado (0-100)
 * @param pontuacaoMedia   média da pontuação de anomalia
 * @param pontuacaoMaxima  maior pontuação de anomalia
 * @param severidadeBaixa  quantidade com severidade BAIXO
 * @param severidadeMedia  quantidade com severidade MEDIO
 * @param severidadeAlta   quantidade com severidade ALTO
 * @param bloqueados       quantidade com ação BLOQUEADO
 */
public record EstatisticaTipoAtaque(TipoAtaque tipoAtaque, long total, double percentual, Double pontuacaoMedia,
                                    Double pontuacaoMaxima, long severidadeBaixa, long severidadeMedia,
                                    long severidadeAlta, long bloqueados) {
}
