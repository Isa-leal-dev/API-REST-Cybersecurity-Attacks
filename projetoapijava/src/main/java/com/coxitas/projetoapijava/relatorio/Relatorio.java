package com.coxitas.projetoapijava.relatorio;

import com.coxitas.projetoapijava.api.dto.FiltroAtaque;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Um pedido de relatório e seu andamento. É lido pela thread da requisição HTTP e alterado pelas
 * threads do pool de relatórios, por isso o estado usa {@code volatile}/{@link AtomicReference}.
 */
public class Relatorio {

    private final UUID id = UUID.randomUUID();
    private final TipoRelatorio tipo;
    private final FiltroAtaque filtro;
    private final String solicitante;
    private final LocalDateTime criadoEm = LocalDateTime.now();
    private final AtomicReference<StatusRelatorio> status = new AtomicReference<>(StatusRelatorio.PENDENTE);
    private volatile LocalDateTime iniciadoEm;
    private volatile LocalDateTime concluidoEm;
    private volatile long registros;
    private volatile Path arquivo;
    private volatile String mensagemErro;
    private volatile CompletableFuture<Path> futuro = new CompletableFuture<>();

    public Relatorio(TipoRelatorio tipo, FiltroAtaque filtro, String solicitante) {
        this.tipo = tipo;
        this.filtro = filtro;
        this.solicitante = solicitante;
    }

    /** Marca como em processamento (só na primeira chamada, mesmo vindo de várias threads). */
    void iniciar() {
        if (status.compareAndSet(StatusRelatorio.PENDENTE, StatusRelatorio.PROCESSANDO)) {
            iniciadoEm = LocalDateTime.now();
        }
    }

    void concluir(Path arquivo, long registros) {
        this.arquivo = arquivo;
        this.registros = registros;
        this.concluidoEm = LocalDateTime.now();
        status.set(StatusRelatorio.CONCLUIDO);
    }

    void falhar(String mensagem) {
        this.mensagemErro = mensagem;
        this.concluidoEm = LocalDateTime.now();
        status.set(StatusRelatorio.ERRO);
    }

    void setFuturo(CompletableFuture<Path> futuro) {
        this.futuro = futuro;
    }

    public UUID getId() { return id; }
    public TipoRelatorio getTipo() { return tipo; }
    public FiltroAtaque getFiltro() { return filtro; }
    public String getSolicitante() { return solicitante; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public StatusRelatorio getStatus() { return status.get(); }
    public LocalDateTime getIniciadoEm() { return iniciadoEm; }
    public LocalDateTime getConcluidoEm() { return concluidoEm; }
    public long getRegistros() { return registros; }
    public Path getArquivo() { return arquivo; }
    public String getMensagemErro() { return mensagemErro; }

    /** Futuro que completa quando o relatório termina (útil para testes e integrações). */
    public CompletableFuture<Path> getFuturo() { return futuro; }
}
