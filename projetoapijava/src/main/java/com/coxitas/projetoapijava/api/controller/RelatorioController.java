package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.relatorio.Relatorio;
import com.coxitas.projetoapijava.relatorio.RelatorioResponse;
import com.coxitas.projetoapijava.relatorio.RelatorioService;
import com.coxitas.projetoapijava.relatorio.SolicitacaoRelatorio;
import com.coxitas.projetoapijava.relatorio.TipoRelatorio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Etapa 08: relatórios gerados de forma assíncrona.
 * <ol>
 *     <li>POST /api/relatorios → 202 Accepted + Location (o processamento continua em outra thread)</li>
 *     <li>GET /api/relatorios/{id} → status PENDENTE / PROCESSANDO / CONCLUIDO / ERRO</li>
 *     <li>GET /api/relatorios/{id}/arquivo → download quando CONCLUIDO (409 antes disso)</li>
 * </ol>
 */
@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios")
public class RelatorioController {

    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Solicita um relatório (CSV ou ESTATISTICAS); a geração é assíncrona")
    @ApiResponse(responseCode = "202", description = "Aceito: acompanhe pelo cabeçalho Location")
    public ResponseEntity<RelatorioResponse> solicitar(@Valid @RequestBody SolicitacaoRelatorio solicitacao,
                                                       Authentication auth) {
        Relatorio r = service.solicitar(solicitacao.tipo(), solicitacao.filtroOuVazio(), auth.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(r.getId()).toUri();
        return ResponseEntity.accepted().location(location).body(RelatorioResponse.de(r));
    }

    @GetMapping
    @Operation(summary = "Lista os relatórios solicitados (mais recentes primeiro)")
    public List<RelatorioResponse> listar() {
        return service.listar().stream().map(RelatorioResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Status de um relatório")
    public RelatorioResponse buscar(@PathVariable UUID id) {
        return RelatorioResponse.de(service.buscar(id));
    }

    @GetMapping("/{id}/arquivo")
    @Operation(summary = "Baixa o arquivo do relatório concluído")
    @ApiResponse(responseCode = "409", description = "Relatório ainda não concluído")
    public ResponseEntity<Resource> baixar(@PathVariable UUID id) {
        Path arquivo = service.arquivo(id);
        boolean csv = service.buscar(id).getTipo() == TipoRelatorio.CSV;
        return ResponseEntity.ok()
                .contentType(csv ? MediaType.parseMediaType("text/csv;charset=UTF-8") : MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.getFileName().toString()).build().toString())
                .body(new FileSystemResource(arquivo));
    }
}
