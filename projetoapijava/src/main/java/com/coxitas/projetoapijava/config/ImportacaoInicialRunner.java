package com.coxitas.projetoapijava.config;

import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.service.ImportacaoCsvService;
import com.coxitas.projetoapijava.service.ResultadoImportacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Ao subir a aplicação, conta os registros do CSV e importa para o banco
 * (somente se {@code app.importacao.habilitada=true} e a tabela estiver vazia).
 */
@Component
public class ImportacaoInicialRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoInicialRunner.class);

    private final ImportacaoProperties properties;
    private final LeitorCsvAtaques leitor;
    private final ImportacaoCsvService importacaoService;
    private final AtaqueCiberneticoRepository repository;

    public ImportacaoInicialRunner(ImportacaoProperties properties, LeitorCsvAtaques leitor,
                                   ImportacaoCsvService importacaoService, AtaqueCiberneticoRepository repository) {
        this.properties = properties;
        this.leitor = leitor;
        this.importacaoService = importacaoService;
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.habilitada()) {
            log.info("Importação automática desabilitada (app.importacao.habilitada=false).");
            return;
        }
        Path arquivo = Path.of(properties.arquivo());
        log.info("CSV {} contém {} registros.", arquivo.toAbsolutePath(), leitor.contarRegistros(arquivo));

        long existentes = repository.count();
        if (existentes > 0) {
            log.info("Tabela ataque_cibernetico já possui {} registros; importação ignorada.", existentes);
            return;
        }
        ResultadoImportacao resultado = importacaoService.importar(arquivo);
        resultado.erros().stream().limit(10).forEach(e -> log.warn("Rejeitado: {}", e.mensagem()));
    }
}
