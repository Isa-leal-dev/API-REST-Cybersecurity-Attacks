package com.coxitas.projetoapijava.relatorio;

import com.coxitas.projetoapijava.api.AtaqueSpecifications;
import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.api.erro.ConflitoException;
import com.coxitas.projetoapijava.api.erro.RecursoNaoEncontradoException;
import com.coxitas.projetoapijava.config.AsyncConfig;
import com.coxitas.projetoapijava.csv.ColunaCsv;
import com.coxitas.projetoapijava.csv.ConversorAtaqueCibernetico;
import com.coxitas.projetoapijava.estatistica.ContagemGrupo;
import com.coxitas.projetoapijava.estatistica.Dimensao;
import com.coxitas.projetoapijava.estatistica.EstatisticaService;
import com.coxitas.projetoapijava.estatistica.EstatisticaTipoAtaque;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.ValorCsv;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Gera relatórios de forma ASSÍNCRONA: o POST responde na hora (202 Accepted) e o trabalho roda
 * no pool {@code relatorio-*}. O cliente consulta o status e baixa o arquivo quando ficar pronto.
 * <ul>
 *     <li>CSV: uma tarefa ({@link CompletableFuture#supplyAsync}) exporta os registros página a página.</li>
 *     <li>ESTATISTICAS: dispara uma consulta por agrupamento EM PARALELO e junta tudo com
 *     {@link CompletableFuture#allOf} — sem bloquear nenhuma thread do pool esperando outra.</li>
 * </ul>
 * Os pedidos ficam em memória (são perdidos ao reiniciar); os arquivos ficam em {@code app.relatorios.diretorio}.
 */
@Service
public class RelatorioService {

    private static final Logger log = LoggerFactory.getLogger(RelatorioService.class);
    static final int TAMANHO_PAGINA_EXPORTACAO = 1000;

    private final Map<UUID, Relatorio> relatorios = new ConcurrentHashMap<>();
    private final Executor executor;
    private final EstatisticaService estatisticas;
    private final AtaqueCiberneticoRepository repository;
    private final JsonMapper jsonMapper;
    private final Path diretorio;

    public RelatorioService(@Qualifier(AsyncConfig.EXECUTOR_RELATORIOS) Executor executor,
                            EstatisticaService estatisticas,
                            AtaqueCiberneticoRepository repository,
                            JsonMapper jsonMapper,
                            @Value("${app.relatorios.diretorio:relatorios/api}") String diretorio) {
        this.executor = executor;
        this.estatisticas = estatisticas;
        this.repository = repository;
        this.jsonMapper = jsonMapper;
        this.diretorio = Path.of(diretorio);
    }

    /** Registra o pedido e inicia a geração em segundo plano. Retorna imediatamente. */
    public Relatorio solicitar(TipoRelatorio tipo, FiltroAtaque filtro, String solicitante) {
        AtaqueSpecifications.de(filtro); // valida o filtro já na requisição (erro 400 síncrono)
        Relatorio relatorio = new Relatorio(tipo, filtro, solicitante);
        relatorios.put(relatorio.getId(), relatorio);

        CompletableFuture<Path> geracao;
        try {
            geracao = switch (tipo) {
                case CSV -> CompletableFuture.supplyAsync(() -> exportarCsv(relatorio), executor);
                case ESTATISTICAS -> gerarEstatisticas(relatorio);
            };
        } catch (RuntimeException e) { // ex.: fila do pool cheia
            geracao = CompletableFuture.failedFuture(e);
        }
        relatorio.setFuturo(geracao.whenComplete((arquivo, erro) -> {
            if (erro != null) {
                Throwable causa = erro instanceof CompletionException && erro.getCause() != null ? erro.getCause() : erro;
                log.error("Relatório {} falhou: {}", relatorio.getId(), causa.getMessage(), causa);
                relatorio.falhar(causa.getMessage());
            } else {
                log.info("Relatório {} ({}) concluído: {} registros em {}", relatorio.getId(), tipo,
                        relatorio.getRegistros(), arquivo);
            }
        }));
        log.info("Relatório {} ({}) solicitado por {}", relatorio.getId(), tipo, solicitante);
        return relatorio;
    }

    public Relatorio buscar(UUID id) {
        Relatorio r = relatorios.get(id);
        if (r == null) {
            throw new RecursoNaoEncontradoException("relatorio.nao-encontrado", id);
        }
        return r;
    }

    public List<Relatorio> listar() {
        return relatorios.values().stream().sorted(Comparator.comparing(Relatorio::getCriadoEm).reversed()).toList();
    }

    /** Arquivo do relatório; 409 se ainda não terminou ou falhou. */
    public Path arquivo(UUID id) {
        Relatorio r = buscar(id);
        if (r.getStatus() != StatusRelatorio.CONCLUIDO) {
            throw new ConflitoException("relatorio.nao-concluido", id, r.getStatus());
        }
        return r.getArquivo();
    }

    // ------------------------------------------------------------------ CSV

    private Path exportarCsv(Relatorio relatorio) {
        relatorio.iniciar();
        log.info("Exportando relatório {} na thread {}", relatorio.getId(), Thread.currentThread().getName());
        Specification<AtaqueCibernetico> spec = AtaqueSpecifications.de(relatorio.getFiltro());
        Path arquivo = novoArquivo(relatorio, "csv");
        long escritos = 0;
        try (Writer writer = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8);
             CSVPrinter printer = CSVFormat.DEFAULT.builder().setHeader(ColunaCsv.cabecalhos()).get().print(writer)) {
            Page<AtaqueCibernetico> pagina;
            int numero = 0;
            do {
                pagina = repository.findAll(spec, PageRequest.of(numero++, TAMANHO_PAGINA_EXPORTACAO, Sort.by("id")));
                for (AtaqueCibernetico a : pagina) {
                    printer.printRecord(linhaCsv(a));
                    escritos++;
                }
            } while (pagina.hasNext());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        relatorio.concluir(arquivo, escritos);
        return arquivo;
    }

    /** Mesmas 25 colunas e formatos do CSV original — o arquivo pode ser reimportado pelo Projeto 1. */
    private static List<String> linhaCsv(AtaqueCibernetico a) {
        return java.util.Arrays.asList(
                a.getDataHora().format(ConversorAtaqueCibernetico.FORMATO_DATA), a.getIpOrigem(), a.getIpDestino(),
                str(a.getPortaOrigem()), str(a.getPortaDestino()), csv(a.getProtocolo()), str(a.getTamanhoPacote()),
                csv(a.getTipoPacote()), csv(a.getTipoTrafego()), a.getDadosPayload(), a.getIndicadoresMalware(),
                str(a.getPontuacaoAnomalia()), a.getAlertasAvisos(), csv(a.getTipoAtaque()), a.getAssinaturaAtaque(),
                csv(a.getAcaoTomada()), csv(a.getNivelSeveridade()), a.getInformacoesUsuario(),
                a.getInformacoesDispositivo(), a.getSegmentoRede(), a.getGeolocalizacao(), a.getInformacoesProxy(),
                a.getLogsFirewall(), a.getAlertasIdsIps(), csv(a.getOrigemLog()));
    }

    // ------------------------------------------------------------------ ESTATISTICAS

    private CompletableFuture<Path> gerarEstatisticas(Relatorio relatorio) {
        FiltroAtaque filtro = relatorio.getFiltro();

        CompletableFuture<Long> total = emParalelo(relatorio, () -> estatisticas.contar(filtro));
        CompletableFuture<List<EstatisticaTipoAtaque>> porTipo =
                emParalelo(relatorio, () -> estatisticas.porTipoAtaque(filtro));
        Map<Dimensao, CompletableFuture<List<ContagemGrupo>>> grupos = new EnumMap<>(Dimensao.class);
        for (Dimensao d : Dimensao.values()) {
            grupos.put(d, emParalelo(relatorio, () -> estatisticas.agrupar(d, filtro)));
        }

        CompletableFuture<?>[] todas = new CompletableFuture<?>[grupos.size() + 2];
        todas[0] = total;
        todas[1] = porTipo;
        System.arraycopy(grupos.values().toArray(CompletableFuture<?>[]::new), 0, todas, 2, grupos.size());

        // quando TODAS terminarem, monta o conteúdo e grava o JSON (join() aqui não bloqueia: já estão prontas)
        return CompletableFuture.allOf(todas).thenApplyAsync(v -> {
            Map<Dimensao, List<ContagemGrupo>> agrupamentos = new EnumMap<>(Dimensao.class);
            grupos.forEach((d, f) -> agrupamentos.put(d, f.join()));
            ConteudoEstatisticas conteudo = new ConteudoEstatisticas(LocalDateTime.now(), filtro, total.join(),
                    porTipo.join(), agrupamentos);
            Path arquivo = novoArquivo(relatorio, "json");
            jsonMapper.writerWithDefaultPrettyPrinter().writeValue(arquivo.toFile(), conteudo);
            relatorio.concluir(arquivo, conteudo.totalAtaques());
            return arquivo;
        }, executor);
    }

    private <T> CompletableFuture<T> emParalelo(Relatorio relatorio, java.util.function.Supplier<T> consulta) {
        return CompletableFuture.supplyAsync(() -> {
            relatorio.iniciar();
            log.debug("Relatório {}: consulta na thread {}", relatorio.getId(), Thread.currentThread().getName());
            return consulta.get();
        }, executor);
    }

    // ------------------------------------------------------------------ util

    private Path novoArquivo(Relatorio relatorio, String extensao) {
        try {
            Files.createDirectories(diretorio);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return diretorio.resolve("relatorio-" + relatorio.getTipo().name().toLowerCase() + "-" + relatorio.getId() + "." + extensao);
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static String csv(ValorCsv v) {
        return v == null ? null : v.getValorCsv();
    }
}
