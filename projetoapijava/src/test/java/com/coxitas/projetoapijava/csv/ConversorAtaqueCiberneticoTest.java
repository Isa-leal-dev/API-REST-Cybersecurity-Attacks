package com.coxitas.projetoapijava.csv;

import com.coxitas.projetoapijava.exception.ConversaoException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConversorAtaqueCiberneticoTest {

    private final LeitorCsvAtaques leitor = new LeitorCsvAtaques();
    private final ConversorAtaqueCibernetico conversor = new ConversorAtaqueCibernetico();

    @Test
    void converteTodosOsCamposDoPrimeiroRegistro() {
        CSVRecord registro = leitor.lerTodos(LeitorCsvAtaquesTest.AMOSTRA).getFirst();

        AtaqueCibernetico a = conversor.converter(registro);

        assertThat(a.getId()).isNull();
        assertThat(a.getDataHora()).isEqualTo(LocalDateTime.of(2023, 5, 30, 6, 33, 58));
        assertThat(a.getIpOrigem()).isEqualTo("103.216.15.12");
        assertThat(a.getIpDestino()).isEqualTo("84.9.164.252");
        assertThat(a.getPortaOrigem()).isEqualTo(31225);
        assertThat(a.getPortaDestino()).isEqualTo(17616);
        assertThat(a.getProtocolo()).isEqualTo(Protocolo.ICMP);
        assertThat(a.getTamanhoPacote()).isEqualTo(503);
        assertThat(a.getTipoPacote()).isEqualTo(TipoPacote.DADOS);
        assertThat(a.getTipoTrafego()).isEqualTo(TipoTrafego.HTTP);
        assertThat(a.getDadosPayload()).startsWith("Qui natus odio");
        assertThat(a.getIndicadoresMalware()).isEqualTo("IoC Detected");
        assertThat(a.getPontuacaoAnomalia()).isEqualTo(28.67);
        assertThat(a.getAlertasAvisos()).isNull(); // vazio no CSV
        assertThat(a.getTipoAtaque()).isEqualTo(TipoAtaque.MALWARE);
        assertThat(a.getAssinaturaAtaque()).isEqualTo("Known Pattern B");
        assertThat(a.getAcaoTomada()).isEqualTo(AcaoTomada.REGISTRADO);
        assertThat(a.getNivelSeveridade()).isEqualTo(NivelSeveridade.BAIXO);
        assertThat(a.getInformacoesUsuario()).isEqualTo("Reyansh Dugal");
        assertThat(a.getInformacoesDispositivo()).startsWith("Mozilla/5.0");
        assertThat(a.getSegmentoRede()).isEqualTo("Segment A");
        assertThat(a.getGeolocalizacao()).isEqualTo("Jamshedpur, Sikkim");
        assertThat(a.getInformacoesProxy()).isEqualTo("150.9.97.135");
        assertThat(a.getLogsFirewall()).isEqualTo("Log Data");
        assertThat(a.getAlertasIdsIps()).isNull();
        assertThat(a.getOrigemLog()).isEqualTo(OrigemLog.SERVIDOR);
    }

    @Test
    void numeroInvalidoLancaConversaoException() {
        List<CSVRecord> registros = leitor.lerTodos(Path.of("src/test/resources/csv/amostra_com_erros.csv"));

        assertThatThrownBy(() -> conversor.converter(registros.get(1)))
                .isInstanceOf(ConversaoException.class)
                .hasMessageContaining("Source Port")
                .hasMessageContaining("abc");
    }

    @Test
    void enumDesconhecidoLancaConversaoException() {
        List<CSVRecord> registros = leitor.lerTodos(Path.of("src/test/resources/csv/amostra_com_erros.csv"));

        assertThatThrownBy(() -> conversor.converter(registros.get(3)))
                .isInstanceOfSatisfying(ConversaoException.class, e -> {
                    assertThat(e.getColuna()).isEqualTo("Attack Type");
                    assertThat(e.getValor()).isEqualTo("Phishing");
                    assertThat(e.getLinha()).isEqualTo(4);
                });
    }
}
