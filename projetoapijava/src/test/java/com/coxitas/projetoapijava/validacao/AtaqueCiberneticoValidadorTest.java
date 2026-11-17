package com.coxitas.projetoapijava.validacao;

import com.coxitas.projetoapijava.exception.ValidacaoException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AtaqueCiberneticoValidadorTest {

    private final Validador<AtaqueCibernetico> validador = new AtaqueCiberneticoValidador();

    static AtaqueCibernetico ataqueValido() {
        return new AtaqueCibernetico(
                LocalDateTime.of(2023, 5, 30, 6, 33, 58), "103.216.15.12", "84.9.164.252",
                31225, 17616, Protocolo.ICMP, 503, TipoPacote.DADOS, TipoTrafego.HTTP,
                "payload", "IoC Detected", 28.67, null, TipoAtaque.MALWARE, "Known Pattern B",
                AcaoTomada.REGISTRADO, NivelSeveridade.BAIXO, "Reyansh Dugal", "Mozilla/5.0",
                "Segment A", "Jamshedpur, Sikkim", "150.9.97.135", "Log Data", null, OrigemLog.SERVIDOR);
    }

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
