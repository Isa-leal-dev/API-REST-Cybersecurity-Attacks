package com.coxitas.projetoapijava.api;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Etapas 04 (filtros combinados) e 05 (paginação e estatísticas por tipo de ataque). */
class FiltroPaginacaoEstatisticaTest extends ApiTestBase {

    private void esperarTotal(String query, int total) throws Exception {
        mvc.perform(get("/api/ataques?" + query).with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(total));
    }

    // ---------- 04: filtros

    @Test
    void filtrosIndividuais() throws Exception {
        esperarTotal("tipoAtaque=DDOS", 3);
        esperarTotal("nivelSeveridade=ALTO", 4);
        esperarTotal("protocolo=ICMP", 2);
        esperarTotal("acaoTomada=BLOQUEADO", 4);
        esperarTotal("dataInicio=2023-01-01T00:00:00", 4);
        esperarTotal("dataFim=2021-12-31T23:59:59", 2);
        esperarTotal("pontuacaoMin=75", 4);
        esperarTotal("pontuacaoMax=20", 2);
        esperarTotal("ipOrigem=192.168.", 2);
        esperarTotal("texto=usuario 172.16", 2);
    }

    @Test
    void filtrosCombinadosUsamAndEntreCamposEOrDentroDoCampo() throws Exception {
        esperarTotal("tipoAtaque=DDOS&nivelSeveridade=ALTO", 2);                                  // #3, #5
        esperarTotal("tipoAtaque=DDOS&tipoAtaque=MALWARE&nivelSeveridade=ALTO&protocolo=TCP", 2); // #1, #3
        esperarTotal("dataInicio=2023-01-01T00:00:00&pontuacaoMin=75&ipOrigem=10.0.", 3);          // #1, #3, #8
        esperarTotal("tipoAtaque=INTRUSAO&acaoTomada=BLOQUEADO&dataInicio=2021-01-01T00:00:00&dataFim=2021-12-31T23:59:59", 1); // #7
        esperarTotal("tipoAtaque=MALWARE&protocolo=ICMP", 0);
    }

    @Test
    void filtroInvalidoRetorna400() throws Exception {
        mvc.perform(get("/api/ataques?dataInicio=2023-12-31T00:00:00&dataFim=2023-01-01T00:00:00").with(analista()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("filtro.datas.invalidas"));
        mvc.perform(get("/api/ataques?pontuacaoMin=90&pontuacaoMax=10").with(analista()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("filtro.pontuacao.invalida"));
        mvc.perform(get("/api/ataques?tipoAtaque=PHISHING").with(analista()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("tipoAtaque"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("valor inválido"));
        mvc.perform(get("/api/ataques?dataInicio=ontem").with(analista()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("dataInicio"));
    }

    // ---------- 05: paginação e ordenação

    @Test
    void paginaEOrdenaResultados() throws Exception {
        mvc.perform(get("/api/ataques?size=3&page=0&sort=pontuacaoAnomalia,desc").with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(3)))
                .andExpect(jsonPath("$.conteudo[*].pontuacaoAnomalia", contains(99.9, 90.0, 80.0)))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanho").value(3))
                .andExpect(jsonPath("$.totalElementos").value(8))
                .andExpect(jsonPath("$.totalPaginas").value(3));

        mvc.perform(get("/api/ataques?size=3&page=2&sort=pontuacaoAnomalia,desc").with(analista()))
                .andExpect(jsonPath("$.conteudo", hasSize(2)))
                .andExpect(jsonPath("$.conteudo[*].pontuacaoAnomalia", contains(20.0, 5.0)));
    }

    @Test
    void ordenacaoPadraoEPorDataDecrescente() throws Exception {
        mvc.perform(get("/api/ataques?size=1").with(analista()))
                .andExpect(jsonPath("$.conteudo[0].dataHora").value("2023-08-10T12:00:00"));
    }

    @Test
    void tamanhoDePaginaLimitadoA100() throws Exception {
        mvc.perform(get("/api/ataques?size=5000").with(analista()))
                .andExpect(jsonPath("$.tamanho").value(100));
    }

    @Test
    void ordenacaoPorCampoInexistenteRetorna400() throws Exception {
        mvc.perform(get("/api/ataques?sort=senha,asc").with(analista()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("paginacao.ordenacao.invalida"))
                .andExpect(jsonPath("$.detail", containsString("senha")));
    }

    // ---------- 05: estatísticas

    @Test
    void estatisticasPorTipoDeAtaque() throws Exception {
        mvc.perform(get("/api/estatisticas/tipos-ataque").with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].total").value(3))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].percentual").value(37.5))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].pontuacaoMedia").value(75.13))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].pontuacaoMaxima").value(99.9))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].severidadeAlta").value(2))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].severidadeMedia").value(1))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].bloqueados").value(1))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'MALWARE')].total").value(2))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'INTRUSAO')].total").value(3));
    }

    @Test
    void estatisticasRespeitamOsFiltros() throws Exception {
        mvc.perform(get("/api/estatisticas/tipos-ataque?nivelSeveridade=ALTO").with(analista()))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].total").value(2))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'MALWARE')].total").value(1))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'INTRUSAO')].total").value(1))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].percentual").value(50.0));
    }

    @Test
    void estatisticasIgnoramExcluidos() throws Exception {
        repository.findById(ids.get(2)).ifPresent(a -> { a.excluir(); repository.save(a); }); // #3 DDOS
        mvc.perform(get("/api/estatisticas/tipos-ataque").with(analista()))
                .andExpect(jsonPath("$[?(@.tipoAtaque == 'DDOS')].total").value(2));
    }

    @Test
    void agrupamentoPorOutrosCampos() throws Exception {
        mvc.perform(get("/api/estatisticas?agruparPor=PROTOCOLO").with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].valor").value("TCP"))   // ordenado do maior para o menor
                .andExpect(jsonPath("$[0].total").value(4))
                .andExpect(jsonPath("$[?(@.valor == 'ICMP')].total").value(2));
        mvc.perform(get("/api/estatisticas?agruparPor=NIVEL_SEVERIDADE&tipoAtaque=INTRUSAO").with(analista()))
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/estatisticas?agruparPor=XYZ").with(analista()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void estatisticasPorMesEmOrdemCronologica() throws Exception {
        mvc.perform(get("/api/estatisticas/por-mes").with(analista()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].mes").value("2021-06"))
                .andExpect(jsonPath("$[7].mes").value("2023-08"))
                .andExpect(jsonPath("$[?(@.mes == '2022-05')].severidadeAlta").value(1))
                .andExpect(jsonPath("$[?(@.mes == '2022-04')].severidadeAlta").value(0))
                .andExpect(jsonPath("$[?(@.mes == '2022-05')].ultimoRegistro").value("2022-05-10T12:00:00"));

        mvc.perform(get("/api/estatisticas/por-mes?tipoAtaque=DDOS&dataInicio=2022-01-01T00:00:00").with(analista()))
                .andExpect(jsonPath("$[*].mes").value(org.hamcrest.Matchers.contains("2022-04", "2022-05", "2023-03")))
                .andExpect(jsonPath("$[*].total").value(org.hamcrest.Matchers.contains(1, 1, 1)));
    }
}
