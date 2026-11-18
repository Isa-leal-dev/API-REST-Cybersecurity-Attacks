package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.csv.LeitorCsvAtaques;
import com.coxitas.projetoapijava.relatorio.Relatorio;
import com.coxitas.projetoapijava.relatorio.RelatorioService;
import com.coxitas.projetoapijava.relatorio.StatusRelatorio;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Etapa 08: relatórios gerados em outra thread com CompletableFuture. */
class RelatorioAssincronoTest extends ApiTestBase {

    @Autowired
    private RelatorioService relatorioService;

    /** Solicita e espera terminar (o futuro completa quando o arquivo está pronto). */
    private UUID solicitarEAguardar(String corpo) throws Exception {
        MvcResult r = mvc.perform(post("/api/relatorios").with(analista()).contentType("application/json").content(corpo))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", matchesPattern(".*/api/relatorios/[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.status", oneOf("PENDENTE", "PROCESSANDO", "CONCLUIDO")))
                .andExpect(jsonPath("$.solicitante").value("analista"))
                .andReturn();
        UUID id = UUID.fromString(JsonPath.read(r.getResponse().getContentAsString(), "$.id"));
        relatorioService.buscar(id).getFuturo().get(10, TimeUnit.SECONDS);
        return id;
    }

    @Test
    void exportaCsvFiltradoNoFormatoOriginal() throws Exception {
        UUID id = solicitarEAguardar("""
                {"tipo": "CSV", "filtro": {"tipoAtaque": ["DDOS"], "nivelSeveridade": ["ALTO"]}}""");

        mvc.perform(get("/api/relatorios/{id}", id).with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.registros").value(2))
                .andExpect(jsonPath("$.download").value("/api/relatorios/" + id + "/arquivo"));

        byte[] csv = mvc.perform(get("/api/relatorios/{id}/arquivo", id).with(analista()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();

        String texto = new String(csv, StandardCharsets.UTF_8);
        assertThat(texto).startsWith("Timestamp,Source IP Address,Destination IP Address,");
        assertThat(texto.lines().skip(1)).hasSize(2).allMatch(l -> l.contains(",DDoS,") && l.contains(",High,"));

        // integração com o Projeto 1: o CSV exportado é lido pelo mesmo leitor da importação
        Path arquivo = Files.createTempFile("export", ".csv");
        Files.write(arquivo, csv);
        assertThat(new LeitorCsvAtaques().contarRegistros(arquivo)).isEqualTo(2);
    }

    @Test
    void geraEstatisticasEmParaleloEmJson() throws Exception {
        UUID id = solicitarEAguardar("{\"tipo\": \"ESTATISTICAS\"}");
        Relatorio relatorio = relatorioService.buscar(id);
        assertThat(relatorio.getStatus()).isEqualTo(StatusRelatorio.CONCLUIDO);
        assertThat(relatorio.getRegistros()).isEqualTo(8);

        mvc.perform(get("/api/relatorios/{id}/arquivo", id).with(analista()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.totalAtaques").value(8))
                .andExpect(jsonPath("$.porTipoAtaque", hasSize(3)))
                .andExpect(jsonPath("$.agrupamentos.PROTOCOLO[0].valor").value("TCP"))
                .andExpect(jsonPath("$.agrupamentos.NIVEL_SEVERIDADE", hasSize(3)))
                .andExpect(jsonPath("$.agrupamentos.ACAO_TOMADA", hasSize(3)));
    }

    @Test
    void relatorioRodaEmThreadSeparada() throws Exception {
        UUID id = solicitarEAguardar("{\"tipo\": \"CSV\"}");
        // o POST já respondeu antes; a geração foi registrada com início e fim próprios
        Relatorio r = relatorioService.buscar(id);
        assertThat(r.getIniciadoEm()).isNotNull();
        assertThat(r.getConcluidoEm()).isAfterOrEqualTo(r.getIniciadoEm());
        mvc.perform(get("/api/relatorios").with(analista()))
                .andExpect(jsonPath("$[*].id", hasItem(id.toString())));
    }

    @Test
    void errosDeRelatorio() throws Exception {
        mvc.perform(post("/api/relatorios").with(analista()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("tipo"));
        mvc.perform(post("/api/relatorios").with(analista()).contentType("application/json")
                        .content("{\"tipo\": \"CSV\", \"filtro\": {\"pontuacaoMin\": 90, \"pontuacaoMax\": 1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("filtro.pontuacao.invalida"));
        mvc.perform(get("/api/relatorios/{id}", UUID.randomUUID()).with(analista()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("relatorio.nao-encontrado"));
        mvc.perform(post("/api/relatorios").contentType("application/json").content("{\"tipo\": \"CSV\"}"))
                .andExpect(status().isUnauthorized());
    }
}
