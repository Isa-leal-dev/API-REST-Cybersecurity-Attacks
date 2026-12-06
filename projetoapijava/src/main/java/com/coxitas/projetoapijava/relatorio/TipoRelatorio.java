package com.coxitas.projetoapijava.relatorio;

public enum TipoRelatorio {
    /** Exporta os ataques filtrados em CSV, no mesmo formato do arquivo original (pode ser reimportado). */
    CSV,
    /** JSON consolidado com totais e agrupamentos, calculados em paralelo. */
    ESTATISTICAS
}
