package com.coxitas.projetoapijava.csv;

import com.coxitas.projetoapijava.exception.CsvLeituraException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lê o arquivo CSV de ataques usando Apache Commons CSV.
 * <p>
 * Atenção: alguns campos (ex.: "Payload Data") contêm quebras de linha dentro de aspas,
 * por isso o número de linhas do arquivo é MAIOR que o número de registros.
 * A contagem precisa ser feita por registro CSV, não por linha de texto.
 */
@Component
public class LeitorCsvAtaques {

    static final CSVFormat FORMATO = CSVFormat.DEFAULT.builder()
            .setHeader()                 // primeira linha = cabeçalho
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .setTrim(true)
            .get();

    /** Conta quantos registros (sem o cabeçalho) existem no arquivo. */
    public long contarRegistros(Path arquivo) {
        long[] total = {0};
        percorrer(arquivo, registro -> total[0]++);
        return total[0];
    }

    /** Lê todos os registros para memória. Indicado apenas para arquivos pequenos. */
    public List<CSVRecord> lerTodos(Path arquivo) {
        List<CSVRecord> registros = new ArrayList<>();
        percorrer(arquivo, registros::add);
        return registros;
    }

    /**
     * Percorre o arquivo registro a registro (streaming), sem carregar tudo na memória.
     * Valida o cabeçalho antes de começar.
     */
    public void percorrer(Path arquivo, Consumer<CSVRecord> consumidor) {
        if (arquivo == null || !Files.isRegularFile(arquivo)) {
            throw new CsvLeituraException("Arquivo CSV não encontrado: " + arquivo);
        }
        try (Reader reader = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8);
             CSVParser parser = FORMATO.parse(reader)) {

            validarCabecalho(parser.getHeaderNames());
            for (CSVRecord registro : parser) {
                consumidor.accept(registro);
            }
        } catch (IOException | UncheckedIOException e) {
            throw new CsvLeituraException("Falha ao ler o arquivo CSV " + arquivo + ": " + e.getMessage(), e);
        }
    }

    private void validarCabecalho(List<String> cabecalho) {
        List<String> esperado = List.of(ColunaCsv.cabecalhos());
        List<String> faltando = esperado.stream().filter(c -> !cabecalho.contains(c)).toList();
        if (!faltando.isEmpty()) {
            throw new CsvLeituraException("Cabeçalho do CSV inválido. Esperadas " + esperado.size()
                    + " colunas; faltando: " + faltando);
        }
    }
}
