package com.coxitas.projetoapijava.validacao;

import com.coxitas.projetoapijava.exception.ValidacaoException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static com.coxitas.projetoapijava.AtaquesDeTeste.ataqueValido;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AtaqueCiberneticoValidadorTest {

    private final Validador<AtaqueCibernetico> validador = new AtaqueCiberneticoValidador();

    @Test
    void ataqueValidoNaoTemErros() {
        assertThat(validador.validar(ataqueValido())).isEmpty();
        assertThat(validador.ehValido(ataqueValido())).isTrue();
    }

    @Test
    void detectaIpPortaEPontuacaoInvalidos() {
        AtaqueCibernetico a = ataqueValido();
        a.setIpOrigem("300.1.1.1");
        a.setPortaDestino(70000);
        a.setPontuacaoAnomalia(-1.0);
        a.setInformacoesProxy("proxy");

        assertThat(validador.validar(a))
                .hasSize(4)
                .anyMatch(e -> e.startsWith("Source IP Address"))
                .anyMatch(e -> e.startsWith("Destination Port"))
                .anyMatch(e -> e.startsWith("Anomaly Scores"))
                .anyMatch(e -> e.startsWith("Proxy Information"));
    }

    @Test
    void detectaCamposObrigatoriosAusentes() {
        AtaqueCibernetico a = ataqueValido();
        a.setDataHora(null);
        a.setTipoAtaque(null);
        a.setIpDestino(" ");

        assertThat(validador.validar(a)).containsExactlyInAnyOrder(
                "Timestamp é obrigatório", "Destination IP Address é obrigatório", "Attack Type é obrigatório");
    }

    @Test
    void validarOuLancarLancaValidacaoException() {
        AtaqueCibernetico a = ataqueValido();
        a.setDataHora(LocalDateTime.now().plusDays(1));

        assertThatThrownBy(() -> validador.validarOuLancar(a, 7))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> {
                    assertThat(e.getLinha()).isEqualTo(7);
                    assertThat(e.getErros()).singleElement().asString().contains("futuro");
                });
    }

    @Test
    void objetoNuloEhInvalido() {
        assertThat(validador.validar(null)).containsExactly("objeto nulo");
    }
}
