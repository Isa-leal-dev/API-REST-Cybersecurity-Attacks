package com.coxitas.projetoapijava.service;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Resumo de uma execução da importação.
 *
 * @param arquivo        CSV importado
 * @param lidos          registros lidos do CSV
 * @param importados     registros novos gravados no banco
 * @param duplicados     registros ignorados por já existirem no banco (ou repetidos no próprio arquivo)
 * @param rejeitados     registros descartados por erro de conversão, validação ou gravação
 * @param erros          detalhes de cada registro rejeitado
 * @param concluida      false se a leitura do arquivo foi interrompida por uma falha grave
 * @param mensagemFalha  descrição da falha grave (null se concluída)
 * @param relatorioErros arquivo CSV com o relatório de erros (null se não houve erros)
 * @param duracao        tempo total da importação
 */
public record ResultadoImportacao(Path arquivo,
                                  long lidos,
                                  long importados,
                                  long duplicados,
                                  long rejeitados,
                                  List<ErroImportacao> erros,
                                  boolean concluida,
                                  String mensagemFalha,
                                  Path relatorioErros,
                                  Duration duracao) {

    public boolean temErros() {
        return !erros.isEmpty() || !concluida;
    }
}
