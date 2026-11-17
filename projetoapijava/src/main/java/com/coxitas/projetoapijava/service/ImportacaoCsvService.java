package com.coxitas.projetoapijava.service;

import com.coxitas.projetoapijava.config.ImportacaoProperties;
import com.coxitas.projetoapijava.csv.ConversorAtaqueCibernetico;
import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import com.coxitas.projetoapijava.exception.CsvLeituraException;
import com.coxitas.projetoapijava.exception.ImportacaoException;
import com.coxitas.projetoapijava.exception.PersistenciaException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.validacao.Validador;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Orquestra a importação: lê o CSV → converte → valida → descarta duplicados → persiste em lotes.
 * <ul>
 *     <li>Registros inválidos não interrompem a importação: são rejeitados e vão para o relatório de erros.</li>
 *     <li>Se um lote falhar no banco, os registros são gravados um a um para isolar o problemático.</li>
 *     <li>Registros já existentes (mesmo hash) são ignorados, então reexecutar a importação não duplica dados.</li>
 *     <li>Uma falha grave de leitura (arquivo ausente, CSV corrompido) encerra a leitura, mas o que já
 *     foi lido é gravado e o resultado indica {@code concluida = false}.</li>
 * </ul>
 */
@Service
public class ImportacaoCsvService {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoCsvService.class);

    private final LeitorCsvAtaques leitor;
    private final ConversorAtaqueCibernetico conversor;
    private final Validador<AtaqueCibernetico> validador;
    private final AtaqueCiberneticoRepository repository;
    private final RelatorioErrosImportacao relatorio;
    private final int tamanhoLote;

    public ImportacaoCsvService(LeitorCsvAtaques leitor,
                                ConversorAtaqueCibernetico conversor,
                                Validador<AtaqueCibernetico> validador,
                                AtaqueCiberneticoRepository repository,
                                RelatorioErrosImportacao relatorio,
                                ImportacaoProperties properties) {
        this.leitor = leitor;
        this.conversor = conversor;
        this.validador = validador;
        this.repository = repository;
        this.relatorio = relatorio;
        this.tamanhoLote = Math.max(1, properties.tamanhoLote());
    }

    public ResultadoImportacao importar(Path arquivo) {
        log.info("Iniciando importação de {}", arquivo.toAbsolutePath());
        Execucao execucao = new Execucao();
        String falhaFatal = null;
        try {
            leitor.percorrer(arquivo, execucao::processar);
        } catch (CsvLeituraException e) {
            falhaFatal = e.getMessage();
            log.error("Importação interrompida após {} registros: {}", execucao.lidos, falhaFatal, e);
        }
        execucao.gravarLote(); // grava o que ficou pendente, mesmo após uma falha de leitura

        Path arquivoRelatorio = relatorio.gerar(execucao.erros, falhaFatal);
        ResultadoImportacao resultado = new ResultadoImportacao(arquivo, execucao.lidos, execucao.importados,
                execucao.duplicados, execucao.erros.size(), List.copyOf(execucao.erros), falhaFatal == null,
                falhaFatal, arquivoRelatorio, Duration.between(execucao.inicio, Instant.now()));
        registrarResumo(resultado);
        return resultado;
    }

    private void registrarResumo(ResultadoImportacao r) {
        log.info("Importação de {} {}: {} lidos, {} importados, {} duplicados (ignorados), {} rejeitados em {} ms",
                r.arquivo(), r.concluida() ? "concluída" : "INTERROMPIDA", r.lidos(), r.importados(),
                r.duplicados(), r.rejeitados(), r.duracao().toMillis());
        if (r.relatorioErros() != null) {
            log.warn("Relatório de erros gerado em {}", r.relatorioErros().toAbsolutePath());
        }
    }

    /** Registro já convertido e validado, aguardando gravação. Guarda o CSVRecord para poder reconverter. */
    private record Pendente(CSVRecord registro, AtaqueCibernetico ataque, String hash) {
    }

    /** Estado mutável de uma execução da importação. */
    private final class Execucao {

        private final Instant inicio = Instant.now();
        private final List<Pendente> lote = new ArrayList<>(tamanhoLote);
        private final List<ErroImportacao> erros = new ArrayList<>();
        private long lidos;
        private long importados;
        private long duplicados;

        void processar(CSVRecord registro) {
            lidos++;
            try {
                AtaqueCibernetico ataque = conversor.converter(registro);
                validador.validarOuLancar(ataque, registro.getRecordNumber());
                lote.add(new Pendente(registro, ataque, ataque.calcularHash()));
            } catch (ImportacaoException e) {
                rejeitar(e);
            }
            if (lote.size() >= tamanhoLote) {
                gravarLote();
            }
        }

        void gravarLote() {
            if (lote.isEmpty()) {
                return;
            }
            List<Pendente> novos = descartarDuplicados();
            lote.clear();
            if (novos.isEmpty()) {
                return;
            }
            try {
                repository.saveAll(novos.stream().map(Pendente::ataque).toList());
                importados += novos.size();
            } catch (RuntimeException e) { // DataAccessException, TransactionException...
                log.warn("Falha ao gravar lote de {} registros ({}). Gravando um a um para isolar o erro.",
                        novos.size(), e.getMessage());
                novos.forEach(this::gravarIndividualmente);
            }
        }

        /** Remove do lote os registros que já estão no banco ou que se repetem dentro do próprio lote. */
        private List<Pendente> descartarDuplicados() {
            Set<String> existentes = repository.findHashesExistentes(lote.stream().map(Pendente::hash).toList());
            Set<String> vistos = new HashSet<>(existentes);
            List<Pendente> novos = new ArrayList<>(lote.size());
            for (Pendente p : lote) {
                if (vistos.add(p.hash())) {
                    novos.add(p);
                } else {
                    duplicados++;
                    log.debug("Registro {} ignorado: já existe no banco", p.registro().getRecordNumber());
                }
            }
            return novos;
        }

        private void gravarIndividualmente(Pendente p) {
            // reconverte: a entidade do lote que falhou pode ter ficado com id atribuído
            AtaqueCibernetico ataque = conversor.converter(p.registro());
            try {
                repository.save(ataque);
                importados++;
            } catch (RuntimeException e) {
                if (repository.existsByHashRegistro(p.hash())) {
                    duplicados++; // gravado por outra execução em paralelo
                } else {
                    rejeitar(new PersistenciaException(p.registro().getRecordNumber(), e));
                }
            }
        }

        private void rejeitar(ImportacaoException e) {
            erros.add(ErroImportacao.de(e));
            log.warn("Registro rejeitado ({}): {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }
}
