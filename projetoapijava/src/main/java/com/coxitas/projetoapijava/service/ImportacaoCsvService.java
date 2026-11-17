package com.coxitas.projetoapijava.service;

import com.coxitas.projetoapijava.config.ImportacaoProperties;
import com.coxitas.projetoapijava.csv.ConversorAtaqueCibernetico;
import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import com.coxitas.projetoapijava.exception.ImportacaoException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.validacao.Validador;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Orquestra a importação: lê o CSV → converte → valida → persiste em lotes.
 * Registros inválidos não interrompem a importação: são contabilizados como rejeitados.
 */
@Service
public class ImportacaoCsvService {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoCsvService.class);
    static final int MAX_ERROS_GUARDADOS = 100;

    private final LeitorCsvAtaques leitor;
    private final ConversorAtaqueCibernetico conversor;
    private final Validador<AtaqueCibernetico> validador;
    private final AtaqueCiberneticoRepository repository;
    private final int tamanhoLote;

    public ImportacaoCsvService(LeitorCsvAtaques leitor,
                                ConversorAtaqueCibernetico conversor,
                                Validador<AtaqueCibernetico> validador,
                                AtaqueCiberneticoRepository repository,
                                ImportacaoProperties properties) {
        this.leitor = leitor;
        this.conversor = conversor;
        this.validador = validador;
        this.repository = repository;
        this.tamanhoLote = Math.max(1, properties.tamanhoLote());
    }

    public ResultadoImportacao importar(Path arquivo) {
        Instant inicio = Instant.now();
        List<AtaqueCibernetico> lote = new ArrayList<>(tamanhoLote);
        List<ErroImportacao> erros = new ArrayList<>();
        long[] lidos = {0};
        long[] importados = {0};
        long[] rejeitados = {0};

        leitor.percorrer(arquivo, registro -> {
            lidos[0]++;
            try {
                AtaqueCibernetico ataque = conversor.converter(registro);
                validador.validarOuLancar(ataque, registro.getRecordNumber());
                lote.add(ataque);
            } catch (ImportacaoException e) {
                rejeitados[0]++;
                if (erros.size() < MAX_ERROS_GUARDADOS) {
                    erros.add(new ErroImportacao(registro.getRecordNumber(), e.getClass().getSimpleName(), e.getMessage()));
                }
                log.debug("Registro rejeitado: {}", e.getMessage());
            }
            if (lote.size() >= tamanhoLote) {
                importados[0] += salvar(lote);
            }
        });
        importados[0] += salvar(lote);

        ResultadoImportacao resultado = new ResultadoImportacao(
                lidos[0], importados[0], rejeitados[0], List.copyOf(erros), Duration.between(inicio, Instant.now()));
        log.info("Importação de {} concluída: {} lidos, {} importados, {} rejeitados em {} ms",
                arquivo, resultado.lidos(), resultado.importados(), resultado.rejeitados(), resultado.duracao().toMillis());
        return resultado;
    }

    private int salvar(List<AtaqueCibernetico> lote) {
        if (lote.isEmpty()) {
            return 0;
        }
        int quantidade = lote.size();
        repository.saveAll(lote);
        lote.clear();
        return quantidade;
    }
}
