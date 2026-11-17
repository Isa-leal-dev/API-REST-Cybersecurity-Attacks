package com.coxitas.projetoapijava.service;

import com.coxitas.projetoapijava.config.ImportacaoProperties;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gera o relatório de erros da importação em CSV (um registro rejeitado por linha),
 * no diretório configurado em {@code app.importacao.diretorio-relatorios}.
 */
@Component
public class RelatorioErrosImportacao {

    private static final Logger log = LoggerFactory.getLogger(RelatorioErrosImportacao.class);
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    static final String[] CABECALHO = {"registro", "tipo", "coluna", "valor", "mensagem"};

    private final Path diretorio;

    public RelatorioErrosImportacao(ImportacaoProperties properties) {
        this.diretorio = Path.of(properties.diretorioRelatorios());
    }

    /**
     * Escreve o relatório e retorna o caminho do arquivo gerado.
     * Se não houver erros, nada é gerado e retorna {@code null}.
     * Uma falha ao escrever o relatório é registrada no log, mas não derruba a importação.
     */
    public Path gerar(List<ErroImportacao> erros, String falhaFatal) {
        if (erros.isEmpty() && falhaFatal == null) {
            return null;
        }
        Path arquivo = diretorio.resolve("erros-importacao-" + LocalDateTime.now().format(CARIMBO) + ".csv");
        try {
            Files.createDirectories(diretorio);
            try (Writer writer = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8);
                 CSVPrinter printer = CSVFormat.DEFAULT.builder().setHeader(CABECALHO).get().print(writer)) {
                if (falhaFatal != null) {
                    printer.printRecord("", "FalhaFatal", "", "", falhaFatal);
                }
                for (ErroImportacao e : erros) {
                    printer.printRecord(e.registro(), e.tipo(), e.coluna(), e.valor(), e.mensagem());
                }
            }
            return arquivo;
        } catch (IOException e) {
            log.error("Não foi possível gravar o relatório de erros em {}: {}", arquivo, e.getMessage(), e);
            return null;
        }
    }
}
