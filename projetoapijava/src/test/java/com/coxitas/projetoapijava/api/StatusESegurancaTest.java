package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.seguranca.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Etapas 01 (resposta HTTP) e 06 (autenticação JWT e autorização por perfil). */
class StatusESegurancaTest extends ApiTestBase {

    @Autowired
    private JwtService jwtService;

    @Test
    void statusEPublicoERespondeJson() throws Exception {
        mvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.mensagem").value("API de ataques cibernéticos em funcionamento"));
    }

    // ---------- login e token

    @Test
    void loginDevolveTokenJwtAssinadoComPerfis() throws Exception {
        String resposta = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("{\"usuario\": \"admin\", \"senha\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario").value("admin"))
                .andExpect(jsonPath("$.perfis", contains("ADMIN", "ANALISTA")))
                .andExpect(jsonPath("$.expiraEm").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(resposta, "$.token");
        String[] partes = token.split("\\.");
        assertThat(partes).hasSize(3); // cabeçalho.payload.assinatura
        String cabecalho = new String(Base64.getUrlDecoder().decode(partes[0]));
        String payload = new String(Base64.getUrlDecoder().decode(partes[1]));
        assertThat(cabecalho).contains("\"alg\":\"HS256\"");
        assertThat(payload).contains("\"sub\":\"admin\"", "\"perfis\":[\"ADMIN\",\"ANALISTA\"]",
                "\"iss\":\"api-ataques-ciberneticos\"", "\"exp\":");
        assertThat(payload).doesNotContain("admin123"); // a senha nunca vai no token

        mvc.perform(get("/api/ataques").with(bearer(token))).andExpect(status().isOk());
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        for (String corpo : List.of("{\"usuario\": \"admin\", \"senha\": \"errada\"}",
                "{\"usuario\": \"ninguem\", \"senha\": \"x\"}")) {
            mvc.perform(post("/api/auth/login").contentType("application/json").content(corpo))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.codigo").value("erro.login.invalido"))
                    .andExpect(jsonPath("$.detail").value("Usuário ou senha inválidos."));
        }
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{\"usuario\": \"admin\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("senha"));
    }

    @Test
    void tokenAdulteradoRetorna401() throws Exception {
        String token = login("analista", "analista123");
        // troca o payload por um que diz ser ADMIN, mantendo a assinatura antiga
        String[] partes = token.split("\\.");
        String falso = Base64.getUrlEncoder().withoutPadding().encodeToString(
                new String(Base64.getUrlDecoder().decode(partes[1])).replace("[\"ANALISTA\"]", "[\"ADMIN\"]").getBytes());
        mvc.perform(delete("/api/ataques/{id}", ids.getFirst()).with(bearer(partes[0] + "." + falso + "." + partes[2])))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")))
                .andExpect(jsonPath("$.codigo").value("erro.token-invalido"));
        mvc.perform(get("/api/ataques").with(bearer("nao.e.jwt"))).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenExpiradoRetorna401() throws Exception {
        String expirado = jwtService.emitir("admin", List.of("ADMIN"), Instant.now().minus(Duration.ofHours(3))).token();
        mvc.perform(get("/api/ataques").with(bearer(expirado)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("erro.token-invalido"))
                .andExpect(jsonPath("$.detail").value("Token JWT inválido ou expirado. Faça login novamente."));
    }

    @Test
    void httpBasicNaoEMaisAceito() throws Exception {
        String basic = Base64.getEncoder().encodeToString("admin:admin123".getBytes());
        mvc.perform(get("/api/ataques").header("Authorization", "Basic " + basic))
                .andExpect(status().isUnauthorized());
    }

    // ---------- autorização

    @Test
    void semCredenciaisRetorna401ComProblemDetail() throws Exception {
        mvc.perform(get("/api/ataques"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Não autenticado"))
                .andExpect(jsonPath("$.codigo").value("erro.nao-autenticado"));
    }

    @Test
    void analistaPodeLerMasNaoAlterar() throws Exception {
        mvc.perform(get("/api/ataques").with(analista())).andExpect(status().isOk());
        mvc.perform(get("/api/estatisticas/tipos-ataque").with(analista())).andExpect(status().isOk());

        mvc.perform(delete("/api/ataques/{id}", ids.getFirst()).with(analista()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"))
                .andExpect(jsonPath("$.codigo").value("erro.acesso-negado"));
        mvc.perform(post("/api/ataques").with(analista()).contentType("application/json").content(jsonAtaque("1.2.3.4", 10)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/importacao").with(analista())).andExpect(status().isForbidden());
    }

    @Test
    void eRetornaUsuarioEPerfis() throws Exception {
        mvc.perform(get("/api/eu").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("admin"))
                .andExpect(jsonPath("$.perfis", containsInAnyOrder("ADMIN", "ANALISTA")));
        mvc.perform(get("/api/eu").with(analista()))
                .andExpect(jsonPath("$.perfis", contains("ANALISTA")));
    }

    @Test
    void erroDeSegurancaTraduzidoParaIngles() throws Exception {
        mvc.perform(get("/api/ataques").header("Accept-Language", "en-US"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.detail").value("Send a valid JWT in the Authorization: Bearer header (get one from POST /api/auth/login)."));
    }
}
