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
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testa a importação contra um banco H2 real.
 * Sem transação de teste (NOT_SUPPORTED) para que cada lote faça commit/rollback de verdade,
 * como acontece na aplicação.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ImportacaoCsvServiceTest {

    static final String CSV = "src/test/resources/csv/";

    @Autowired
    private AtaqueCiberneticoRepository repository;

    @TempDir
    Path diretorioRelatorios;

    private ImportacaoCsvService service;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        // lote de 2 para exercitar várias gravações em sequência
        ImportacaoProperties properties = new ImportacaoProperties(false, "", 2, diretorioRelatorios.toString());
        service = new ImportacaoCsvService(new LeitorCsvAtaques(), new ConversorAtaqueCibernetico(),
                new AtaqueCiberneticoValidador(), repository, new RelatorioErrosImportacao(properties), properties);
    }

    private ResultadoImportacao importar(String arquivo) {
        return service.importar(Path.of(CSV + arquivo));
    }

    // ---------- 07: persistência ----------

    @Test
    void importaTodosOsRegistrosValidos() {
        ResultadoImportacao r = importar("amostra_valida.csv");

        assertThat(r.concluida()).isTrue();
        assertThat(r.lidos()).isEqualTo(5);
        assertThat(r.importados()).isEqualTo(5);
        assertThat(r.duplicados()).isZero();
        assertThat(r.rejeitados()).isZero();
        assertThat(r.relatorioErros()).isNull();
        assertThat(repository.count()).isEqualTo(5);

        AtaqueCibernetico salvo = repository.findAll().getFirst();
        assertThat(salvo.getId()).isNotNull();
        assertThat(salvo.getHashRegistro()).hasSize(64).isEqualTo(salvo.calcularHash());
        assertThat(repository.countByTipoAtaque(TipoAtaque.MALWARE)).isPositive();
    }

    // ---------- 08: falhas e relatório de erros ----------

    @Test
    void rejeitaRegistrosInvalidosEGeraRelatorio() throws Exception {
        ResultadoImportacao r = importar("amostra_com_erros.csv");

        assertThat(r.concluida()).isTrue();
        assertThat(r.lidos()).isEqualTo(6);
        assertThat(r.importados()).isEqualTo(3);
        assertThat(r.rejeitados()).isEqualTo(3);
        assertThat(repository.count()).isEqualTo(3);
        assertThat(r.erros()).extracting(ErroImportacao::registro).containsExactly(2L, 4L, 6L);
        assertThat(r.erros()).extracting(ErroImportacao::tipo)
                .containsExactly("ConversaoException", "ConversaoException", "ValidacaoException");
        assertThat(r.erros().getFirst().coluna()).isEqualTo("Source Port");
        assertThat(r.erros().getFirst().valor()).isEqualTo("abc");

        assertThat(r.relatorioErros()).exists().hasParent(diretorioRelatorios);
        List<String> linhas = Files.readAllLines(r.relatorioErros());
        assertThat(linhas).hasSize(4); // cabeçalho + 3 erros
        assertThat(linhas.getFirst()).isEqualTo("registro,tipo,coluna,valor,mensagem");
        assertThat(linhas.get(1)).startsWith("2,ConversaoException,Source Port,abc,");
        assertThat(linhas.get(3)).startsWith("6,ValidacaoException,,,").contains("Destination IP Address", "Anomaly Scores");
    }

    @Test
    void falhaNoBancoIsolaORegistroProblematico() {
        // o 2º registro tem payload maior que a coluna: o lote falha e é regravado um a um
        ResultadoImportacao r = importar("amostra_payload_grande.csv");

        assertThat(r.importados()).isEqualTo(2);
        assertThat(r.rejeitados()).isEqualTo(1);
        assertThat(repository.count()).isEqualTo(2);
        assertThat(r.erros()).singleElement().satisfies(e -> {
            assertThat(e.registro()).isEqualTo(2);
            assertThat(e.tipo()).isEqualTo("PersistenciaException");
        });
    }

    @Test
    void csvCorrompidoInterrompeMasGravaOQueFoiLido() {
        ResultadoImportacao r = importar("amostra_truncada.csv");

        assertThat(r.concluida()).isFalse();
        assertThat(r.mensagemFalha()).isNotBlank();
        assertThat(r.importados()).isEqualTo(3);
        assertThat(repository.count()).isEqualTo(3);
        assertThat(r.relatorioErros()).exists();
    }

    @Test
    void arquivoInexistenteNaoLancaExcecaoEIndicaFalha() {
        ResultadoImportacao r = importar("nao_existe.csv");

        assertThat(r.concluida()).isFalse();
        assertThat(r.mensagemFalha()).contains("não encontrado");
        assertThat(r.lidos()).isZero();
        assertThat(repository.count()).isZero();
    }

    // ---------- 09: idempotência ----------

    @Test
    void reimportarOMesmoArquivoNaoDuplica() {
        ResultadoImportacao primeira = importar("amostra_valida.csv");
        ResultadoImportacao segunda = importar("amostra_valida.csv");

        assertThat(primeira.importados()).isEqualTo(5);
        assertThat(segunda.lidos()).isEqualTo(5);
        assertThat(segunda.importados()).isZero();
        assertThat(segunda.duplicados()).isEqualTo(5);
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void importaSomenteOsRegistrosNovos() {
        importar("amostra_com_erros.csv");          // grava os registros 1, 3 e 5 da amostra
        ResultadoImportacao r = importar("amostra_valida.csv");

        assertThat(r.importados()).isEqualTo(2);    // registros 2 e 4 ainda não estavam no banco
        assertThat(r.duplicados()).isEqualTo(3);
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void registrosRepetidosNoProprioArquivoSaoIgnorados() {
        ResultadoImportacao r = importar("amostra_com_duplicados.csv");

        assertThat(r.lidos()).isEqualTo(6);
        assertThat(r.importados()).isEqualTo(4);
        assertThat(r.duplicados()).isEqualTo(2);
        assertThat(repository.count()).isEqualTo(4);
    }
}
