package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Etapas 02 (registro real em JSON), 03 (CRUD com exclusão lógica) e 07 (códigos HTTP de erro). */
class AtaqueCrudTest extends ApiTestBase {

    // ---------- 02: leitura

    @Test
    void buscaRegistroDoBancoEmJson() throws Exception {
        mvc.perform(get("/api/ataques/{id}", ids.getFirst()).with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ids.getFirst()))
                .andExpect(jsonPath("$.dataHora").value("2023-01-10T12:00:00"))
                .andExpect(jsonPath("$.ipOrigem").value("10.0.0.1"))
                .andExpect(jsonPath("$.protocolo").value("TCP"))
                .andExpect(jsonPath("$.tipoAtaque").value("MALWARE"))
                .andExpect(jsonPath("$.nivelSeveridade").value("ALTO"))
                .andExpect(jsonPath("$.pontuacaoAnomalia").value(90.0))
                .andExpect(jsonPath("$.excluidoEm").doesNotExist());
    }

    // ---------- 03: criar / atualizar / excluir / restaurar

    @Test
    void criaAtaqueERetorna201ComLocation() throws Exception {
        String location = mvc.perform(post("/api/ataques").with(admin())
                        .contentType("application/json").content(jsonAtaque("203.0.113.9", 42.5)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/api/ataques/\\d+")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.ipOrigem").value("203.0.113.9"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location).with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.pontuacaoAnomalia").value(42.5));
        assertThat(repository.count()).isEqualTo(9);
    }

    @Test
    void criarDuplicadoRetorna409() throws Exception {
        mvc.perform(post("/api/ataques").with(admin()).contentType("application/json").content(jsonAtaque("203.0.113.9", 1)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/ataques").with(admin()).contentType("application/json").content(jsonAtaque("203.0.113.9", 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ataque.duplicado"))
                .andExpect(jsonPath("$.title").value("Conflito"));
    }

    @Test
    void atualizaTodosOsCampos() throws Exception {
        mvc.perform(put("/api/ataques/{id}", ids.getFirst()).with(admin())
                        .contentType("application/json").content(jsonAtaque("198.51.100.7", 12.34)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ids.getFirst()))
                .andExpect(jsonPath("$.ipOrigem").value("198.51.100.7"))
                .andExpect(jsonPath("$.tipoAtaque").value("MALWARE"))
                .andExpect(jsonPath("$.nivelSeveridade").value("BAIXO"));

        AtaqueCibernetico salvo = repository.findById(ids.getFirst()).orElseThrow();
        assertThat(salvo.getPontuacaoAnomalia()).isEqualTo(12.34);
        // o hash de origem não muda: reimportar o CSV não recria o registro original
        assertThat(salvo.getHashRegistro()).isNotEqualTo(salvo.calcularHash());
    }

    @Test
    void exclusaoLogicaEsconderMasMantemNoBancoERestaura() throws Exception {
        Long id = ids.getFirst();
        mvc.perform(delete("/api/ataques/{id}", id).with(admin())).andExpect(status().isNoContent());

        // continua no banco, mas some das consultas
        assertThat(repository.findById(id)).get().extracting(AtaqueCibernetico::getExcluidoEm).isNotNull();
        mvc.perform(get("/api/ataques/{id}", id).with(admin())).andExpect(status().isNotFound());
        mvc.perform(get("/api/ataques").with(admin())).andExpect(jsonPath("$.totalElementos").value(7));
        mvc.perform(get("/api/ataques?situacao=EXCLUIDOS").with(admin()))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].id").value(id))
                .andExpect(jsonPath("$.conteudo[0].excluidoEm").isNotEmpty());
        mvc.perform(get("/api/ataques?situacao=TODOS").with(admin())).andExpect(jsonPath("$.totalElementos").value(8));

        // excluir de novo → 404; restaurar → volta a aparecer
        mvc.perform(delete("/api/ataques/{id}", id).with(admin())).andExpect(status().isNotFound());
        mvc.perform(post("/api/ataques/{id}/restaurar", id).with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.excluidoEm").doesNotExist());
        mvc.perform(get("/api/ataques/{id}", id).with(admin())).andExpect(status().isOk());
        mvc.perform(post("/api/ataques/{id}/restaurar", id).with(admin()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("ataque.nao-excluido"));
    }

    // ---------- 07: erros

    @Test
    void idInexistenteRetorna404Traduzido() throws Exception {
        mvc.perform(get("/api/ataques/999999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Ataque cibernético 999999 não encontrado."))
                .andExpect(jsonPath("$.codigo").value("ataque.nao-encontrado"))
                .andExpect(jsonPath("$.instance").value("/api/ataques/999999"));

        mvc.perform(get("/api/ataques/999999?lang=en").with(admin()))
                .andExpect(jsonPath("$.title").value("Not found"))
                .andExpect(jsonPath("$.detail").value("Cyber attack 999999 not found."));
    }

    @Test
    void corpoInvalidoRetorna400ComErrosPorCampo() throws Exception {
        String invalido = jsonAtaque("999.1.1.1", 150).replace("\"portaOrigem\": 31225", "\"portaOrigem\": 70000")
                .replace("\"protocolo\": \"ICMP\",", "");
        mvc.perform(post("/api/ataques").with(admin()).contentType("application/json").content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("erro.validacao"))
                .andExpect(jsonPath("$.erros", hasSize(4)))
                .andExpect(jsonPath("$.erros[?(@.campo == 'ipOrigem')].mensagem").value("deve ser um endereço IPv4 válido"))
                .andExpect(jsonPath("$.erros[?(@.campo == 'portaOrigem')].mensagem").value("deve ser menor ou igual a 65535"))
                .andExpect(jsonPath("$.erros[?(@.campo == 'pontuacaoAnomalia')]").exists())
                .andExpect(jsonPath("$.erros[?(@.campo == 'protocolo')].mensagem").value("é obrigatório"));
    }

    @Test
    void errosDeValidacaoEmIngles() throws Exception {
        mvc.perform(post("/api/ataques").with(admin()).header("Accept-Language", "en")
                        .contentType("application/json").content(jsonAtaque("abc", 10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("One or more fields are invalid."))
                .andExpect(jsonPath("$.erros[0].mensagem").value("must be a valid IPv4 address"));
    }

    @Test
    void jsonMalformadoRetorna400() throws Exception {
        mvc.perform(post("/api/ataques").with(admin()).contentType("application/json").content("{ isto não é json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição está ausente ou não é um JSON válido."));
        mvc.perform(post("/api/ataques").with(admin()).contentType("application/json")
                        .content(jsonAtaque("1.2.3.4", 1).replace("\"MALWARE\"", "\"PHISHING\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void idComTipoErradoRetorna400() throws Exception {
        mvc.perform(get("/api/ataques/abc").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valor 'abc' inválido para o parâmetro 'id'."));
    }

    @Test
    void metodoNaoSuportadoRetorna405() throws Exception {
        mvc.perform(patch("/api/ataques/{id}", ids.getFirst()).with(admin()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.title").value("Método não permitido"));
    }

    @Test
    void tipoDeConteudoNaoSuportadoRetorna415() throws Exception {
        mvc.perform(post("/api/ataques").with(admin()).contentType("text/plain").content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void rotaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/nao-existe").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("O recurso solicitado não existe."));
    }
}
