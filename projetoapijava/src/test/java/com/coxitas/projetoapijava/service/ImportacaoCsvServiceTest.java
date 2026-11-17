package com.coxitas.projetoapijava.service;

import com.coxitas.projetoapijava.config.ImportacaoProperties;
import com.coxitas.projetoapijava.csv.ConversorAtaqueCibernetico;
import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.validacao.AtaqueCiberneticoValidador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ImportacaoCsvServiceTest {

    @Autowired
    private AtaqueCiberneticoRepository repository;

    private ImportacaoCsvService service;

    @BeforeEach
    void setUp() {
        // lote de 2 para exercitar várias gravações em sequência
        service = new ImportacaoCsvService(new LeitorCsvAtaques(), new ConversorAtaqueCibernetico(),
                new AtaqueCiberneticoValidador(), repository, new ImportacaoProperties(false, "", 2));
    }

    @Test
    void importaTodosOsRegistrosValidos() {
        ResultadoImportacao r = service.importar(Path.of("src/test/resources/csv/amostra_valida.csv"));

        assertThat(r.lidos()).isEqualTo(5);
        assertThat(r.importados()).isEqualTo(5);
        assertThat(r.rejeitados()).isZero();
        assertThat(repository.count()).isEqualTo(5);

        AtaqueCibernetico salvo = repository.findAll().getFirst();
        assertThat(salvo.getId()).isNotNull();
        assertThat(salvo.getDadosPayload()).contains("\n");
        assertThat(repository.countByTipoAtaque(TipoAtaque.MALWARE)).isPositive();
    }

    @Test
    void rejeitaRegistrosInvalidosSemInterromperAImportacao() {
        ResultadoImportacao r = service.importar(Path.of("src/test/resources/csv/amostra_com_erros.csv"));

        assertThat(r.lidos()).isEqualTo(6);
        assertThat(r.importados()).isEqualTo(3);
        assertThat(r.rejeitados()).isEqualTo(3);
        assertThat(repository.count()).isEqualTo(3);
        assertThat(r.erros()).extracting(ErroImportacao::registro).containsExactly(2L, 4L, 6L);
        assertThat(r.erros()).extracting(ErroImportacao::tipo)
                .containsExactly("ConversaoException", "ConversaoException", "ValidacaoException");
    }
}
