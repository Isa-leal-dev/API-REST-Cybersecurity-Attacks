package com.coxitas.projetoapijava.csv;

import com.coxitas.projetoapijava.validacao.AtaqueCiberneticoValidador;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/** Roda apenas se o dataset do Kaggle estiver em data/cybersecurity_attacks.csv. */
@EnabledIf("datasetDisponivel")
class DatasetCompletoTest {

    static final Path DATASET = Path.of("data/cybersecurity_attacks.csv");

    static boolean datasetDisponivel() {
        return Files.isRegularFile(DATASET);
    }

    @Test
    void datasetTem40000Registros() {
        assertThat(new LeitorCsvAtaques().contarRegistros(DATASET)).isEqualTo(40_000);
    }

    @Test
    void todosOsRegistrosSaoConvertidosEValidos() {
        ConversorAtaqueCibernetico conversor = new ConversorAtaqueCibernetico();
        AtaqueCiberneticoValidador validador = new AtaqueCiberneticoValidador();
        AtomicLong validos = new AtomicLong();

        new LeitorCsvAtaques().percorrer(DATASET, r -> {
            validador.validarOuLancar(conversor.converter(r), r.getRecordNumber());
            validos.incrementAndGet();
        });

        assertThat(validos.get()).isEqualTo(40_000);
    }
}
