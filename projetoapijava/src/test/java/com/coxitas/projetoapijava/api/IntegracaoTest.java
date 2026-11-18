package com.coxitas.projetoapijava.api;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Etapas 09 (i18n e página web) e 10 (integração com o Projeto 1 e documentação OpenAPI). */
class IntegracaoTest extends ApiTestBase {

    @Test
    void textosDaPaginaEmPortuguesEIngles() throws Exception {
        mvc.perform(get("/api/i18n"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idioma").value("pt-BR"))
                .andExpect(jsonPath("$.mensagens['web.titulo']").value("Ataques Cibernéticos"))
                .andExpect(jsonPath("$.mensagens['enum.NivelSeveridade.ALTO']").value("Alta"))
                .andExpect(jsonPath("$.mensagens['erro.interno']").doesNotExist()); // só web.* e enum.*

        mvc.perform(get("/api/i18n?lang=en"))
                .andExpect(jsonPath("$.idioma").value("en"))
                .andExpect(jsonPath("$.mensagens['web.titulo']").value("Cyber Attacks"))
                .andExpect(jsonPath("$.mensagens['enum.NivelSeveridade.ALTO']").value("High"));

        mvc.perform(get("/api/i18n").header("Accept-Language", "en-GB,en;q=0.9"))
                .andExpect(jsonPath("$.idioma").value("en"));
        mvc.perform(get("/api/i18n?lang=ja")) // não suportado → padrão
                .andExpect(jsonPath("$.idioma").value("pt-BR"));
    }

    @Test
    void ingleseportuguesTemAsMesmasChaves() throws Exception {
        String pt = mvc.perform(get("/api/i18n?lang=pt-BR")).andReturn().getResponse().getContentAsString();
        String en = mvc.perform(get("/api/i18n?lang=en")).andReturn().getResponse().getContentAsString();
        java.util.Map<String, Object> chavesPt = com.jayway.jsonpath.JsonPath.read(pt, "$.mensagens");
        java.util.Map<String, Object> chavesEn = com.jayway.jsonpath.JsonPath.read(en, "$.mensagens");
        org.assertj.core.api.Assertions.assertThat(chavesEn.keySet()).isEqualTo(chavesPt.keySet());
    }

    @Test
    void paginaWebEPublica() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("js/app.js")));
        mvc.perform(get("/js/app.js")).andExpect(status().isOk());
        mvc.perform(get("/css/app.css")).andExpect(status().isOk());
    }

    @Test
    void documentacaoOpenApiPublica() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API de Ataques Cibernéticos"))
                .andExpect(jsonPath("$.paths['/api/ataques']").exists())
                .andExpect(jsonPath("$.paths['/api/ataques/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/estatisticas/tipos-ataque']").exists())
                .andExpect(jsonPath("$.paths['/api/relatorios']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void importacaoDoProjeto1PelaApiEIdempotente() throws Exception {
        repository.deleteAll();
        mvc.perform(post("/api/importacao").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.concluida").value(true))
                .andExpect(jsonPath("$.lidos").value(5))
                .andExpect(jsonPath("$.importados").value(5));
        mvc.perform(post("/api/importacao").with(admin()))
                .andExpect(jsonPath("$.importados").value(0))
                .andExpect(jsonPath("$.duplicados").value(5));

        // os dados importados ficam disponíveis na API
        mvc.perform(get("/api/ataques?ipOrigem=103.216.15.12").with(analista()))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].geolocalizacao").value("Jamshedpur, Sikkim"));
    }

    @Test
    void registroExcluidoNaoVoltaAoReimportar() throws Exception {
        repository.deleteAll();
        mvc.perform(post("/api/importacao").with(admin())).andExpect(jsonPath("$.importados").value(5));
        Long id = repository.findAll().getFirst().getId();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/ataques/{id}", id)
                .with(admin())).andExpect(status().isNoContent());

        mvc.perform(post("/api/importacao").with(admin()))
                .andExpect(jsonPath("$.importados").value(0))
                .andExpect(jsonPath("$.duplicados").value(5));
        mvc.perform(get("/api/ataques").with(admin())).andExpect(jsonPath("$.totalElementos").value(4));
    }
}
