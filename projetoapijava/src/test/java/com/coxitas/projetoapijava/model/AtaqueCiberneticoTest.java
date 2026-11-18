package com.coxitas.projetoapijava.model;

import com.coxitas.projetoapijava.csv.ConversorAtaqueCibernetico;
import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static com.coxitas.projetoapijava.AtaquesDeTeste.ataqueValido;
import static org.assertj.core.api.Assertions.assertThat;

class AtaqueCiberneticoTest {

    /**
     * Valor gravado no banco pela primeira importação do 1º registro do CSV. Se este teste quebrar,
     * a fórmula do hash mudou e uma nova importação DUPLICARIA todos os registros já existentes.
     */
    @Test
    void hashEEstavelEntreVersoes() {
        var registro = new LeitorCsvAtaques().lerTodos(Path.of("src/test/resources/csv/amostra_valida.csv")).getFirst();
        AtaqueCibernetico primeiro = new ConversorAtaqueCibernetico().converter(registro);

        assertThat(primeiro.calcularHash())
                .isEqualTo("595dff24c570276c6e748595ebde5168760aa06e3c42c9c6d95e514ec088036a");
    }

    @Test
    void mesmoConteudoGeraMesmoHash() {
        assertThat(ataqueValido().calcularHash())
                .isEqualTo(ataqueValido().calcularHash())
                .hasSize(64)
                .matches("[0-9a-f]{64}");
    }

    @Test
    void qualquerCampoDiferenteGeraHashDiferente() {
        AtaqueCibernetico outro = ataqueValido();
        outro.setPortaDestino(outro.getPortaDestino() + 1);

        assertThat(outro.calcularHash()).isNotEqualTo(ataqueValido().calcularHash());
    }

    @Test
    void campoVazioEDiferenteDeOutroCampoVazio() {
        // "a" + "" e "" + "a" não podem colidir: os campos são separados
        AtaqueCibernetico a = ataqueValido();
        a.setAlertasAvisos("x");
        a.setAlertasIdsIps(null);
        AtaqueCibernetico b = ataqueValido();
        b.setAlertasAvisos(null);
        b.setAlertasIdsIps("x");

        assertThat(a.calcularHash()).isNotEqualTo(b.calcularHash());
    }
}
