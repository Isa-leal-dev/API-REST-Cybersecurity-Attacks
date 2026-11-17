package com.coxitas.projetoapijava.model;

import org.junit.jupiter.api.Test;

import static com.coxitas.projetoapijava.AtaquesDeTeste.ataqueValido;
import static org.assertj.core.api.Assertions.assertThat;

class AtaqueCiberneticoTest {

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
