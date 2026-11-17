package com.coxitas.projetoapijava;

import com.coxitas.projetoapijava.config.ImportacaoInicialRunner;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.service.ImportacaoCsvService;
import com.coxitas.projetoapijava.service.ResultadoImportacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste ponta a ponta: sobe a aplicação inteira com a importação habilitada,
 * como em produção, e verifica o banco, o relatório de erros e a reexecução.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:processo-completo;DB_CLOSE_DELAY=-1",
        "app.importacao.habilitada=true",
        "app.importacao.arquivo=src/test/resources/csv/amostra_com_erros.csv",
        "app.importacao.diretorio-relatorios=target/relatorios-teste"
})
class ProcessoCompletoTest {

    static final Path CSV = Path.of("src/test/resources/csv/amostra_com_erros.csv");

    @Autowired
    private AtaqueCiberneticoRepository repository;

    @Autowired
    private ImportacaoCsvService importacaoService;

    @Autowired
    private ImportacaoInicialRunner runner;

    @Test
    void importaNaInicializacaoEReexecutaSemDuplicar() throws Exception {
        // a aplicação já importou ao subir: 6 lidos, 3 válidos
        assertThat(repository.count()).isEqualTo(3);

        // rodar o runner de novo (como reiniciar a aplicação) não duplica nada
        runner.run(new DefaultApplicationArguments());
        assertThat(repository.count()).isEqualTo(3);

        ResultadoImportacao r = importacaoService.importar(CSV);
        assertThat(r.concluida()).isTrue();
        assertThat(r.importados()).isZero();
        assertThat(r.duplicados()).isEqualTo(3);
        assertThat(r.rejeitados()).isEqualTo(3);
        assertThat(r.relatorioErros()).exists();
    }
}
