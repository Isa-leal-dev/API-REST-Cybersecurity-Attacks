package com.coxitas.projetoapijava.service;

import java.time.Duration;
import java.util.List;

/**
 * Resumo de uma importação.
 *
 * @param lidos      registros lidos do CSV
 * @param importados registros válidos gravados no banco
 * @param rejeitados registros descartados por erro de conversão ou validação
 * @param erros      amostra dos erros (limitada para não estourar memória)
 * @param duracao    tempo total da importação
 */
public record ResultadoImportacao(long lidos, long importados, long rejeitados,
                                  List<ErroImportacao> erros, Duration duracao) {
}
