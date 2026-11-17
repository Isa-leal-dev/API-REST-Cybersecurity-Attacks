package com.coxitas.projetoapijava.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configurações da importação do CSV (prefixo {@code app.importacao} no application.yaml).
 *
 * @param habilitada          se true, importa o CSV ao iniciar a aplicação
 * @param arquivo             caminho do arquivo CSV
 * @param tamanhoLote         quantidade de registros salvos por vez no banco
 * @param diretorioRelatorios onde os relatórios de erros são gravados
 */
@ConfigurationProperties(prefix = "app.importacao")
public record ImportacaoProperties(
        @DefaultValue("false") boolean habilitada,
        @DefaultValue("data/cybersecurity_attacks.csv") String arquivo,
        @DefaultValue("1000") int tamanhoLote,
        @DefaultValue("relatorios") String diretorioRelatorios) {
}
