package com.coxitas.projetoapijava.csv;

import com.coxitas.projetoapijava.exception.CsvLeituraException;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeitorCsvAtaquesTest {

    static final Path AMOSTRA = Path.of("src/test/resources/csv/amostra_valida.csv");

    private final LeitorCsvAtaques leitor = new LeitorCsvAtaques();

    @Test
    void contaRegistrosENaoLinhas() throws Exception {
        // O payload do 1º registro tem quebra de linha: o arquivo tem mais linhas que registros
        assertThat(Files.readAllLines(AMOSTRA)).hasSizeGreaterThan(6);
        assertThat(leitor.contarRegistros(AMOSTRA)).isEqualTo(5);
    }

    @Test
    void leAs25ColunasDeCadaRegistro() {
        List<CSVRecord> registros = leitor.lerTodos(AMOSTRA);

        assertThat(registros).hasSize(5);
        assertThat(registros).allSatisfy(r -> assertThat(r.size()).isEqualTo(25));
        assertThat(registros.getFirst().get("Payload Data")).contains("\n");
        assertThat(registros.getFirst().get("Geo-location Data")).isEqualTo("Jamshedpur, Sikkim");
    }

    @Test
    void arquivoInexistenteLancaExcecao() {
        assertThatThrownBy(() -> leitor.contarRegistros(Path.of("nao-existe.csv")))
                .isInstanceOf(CsvLeituraException.class)
                .hasMessageContaining("não encontrado");
    }

    @Test
    void cabecalhoInvalidoLancaExcecao() {
        assertThatThrownBy(() -> leitor.contarRegistros(Path.of("src/test/resources/csv/cabecalho_invalido.csv")))
                .isInstanceOf(CsvLeituraException.class)
                .hasMessageContaining("Log Source");
    }
}
