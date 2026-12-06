package com.coxitas.projetoapijava.config;

import com.coxitas.projetoapijava.service.ImportacaoCsvService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Importa o CSV ao subir a aplicação quando {@code app.importacao.habilitada=true}.
 * A importação é idempotente: rodar de novo só grava registros que ainda não estão no banco.
 */
@Component
public class ImportacaoInicialRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoInicialRunner.class);

    private final ImportacaoProperties properties;
    private final ImportacaoCsvService importacaoService;

    public ImportacaoInicialRunner(ImportacaoProperties properties, ImportacaoCsvService importacaoService) {
        this.properties = properties;
        this.importacaoService = importacaoService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.habilitada()) {
            log.info("Importação automática desabilitada (app.importacao.habilitada=false).");
            return;
        }
        importacaoService.importar(Path.of(properties.arquivo()));
    }
}
