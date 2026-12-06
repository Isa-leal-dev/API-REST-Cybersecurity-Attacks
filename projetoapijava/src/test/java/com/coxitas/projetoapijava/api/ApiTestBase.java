package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.jayway.jsonpath.JsonPath;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes da API: sobe a aplicação inteira (H2 em memória) e grava 8 ataques conhecidos
 * antes de cada teste. Todas as subclasses compartilham o mesmo contexto Spring (mais rápido).
 * <pre>
 *  #  tipo      severidade  protocolo  ação        data        pontuação  ip origem
 *  1  MALWARE   ALTO        TCP        BLOQUEADO   2023-01-10  90.0       10.0.0.1
 *  2  MALWARE   BAIXO       UDP        REGISTRADO  2023-02-10  20.0       10.0.0.2
 *  3  DDOS      ALTO        TCP        BLOQUEADO   2023-03-10  75.5       10.0.1.1
 *  4  DDOS      MEDIO       ICMP       IGNORADO    2022-04-10  50.0       192.168.0.1
 *  5  DDOS      ALTO        UDP        REGISTRADO  2022-05-10  99.9       192.168.0.2
 *  6  INTRUSAO  BAIXO       TCP        IGNORADO    2021-06-10   5.0       172.16.0.1
 *  7  INTRUSAO  MEDIO       TCP        BLOQUEADO   2021-07-10  60.0       172.16.0.2
 *  8  INTRUSAO  ALTO        ICMP       BLOQUEADO   2023-08-10  80.0       10.0.2.1
 * </pre>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:api;DB_CLOSE_DELAY=-1",
        "app.importacao.arquivo=src/test/resources/csv/amostra_valida.csv",
        "app.importacao.diretorio-relatorios=target/relatorios-teste"
})
@AutoConfigureMockMvc
public abstract class ApiTestBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected AtaqueCiberneticoRepository repository;

    /** Ids dos 8 ataques, na ordem da tabela acima (índice 0 = #1). */
    protected List<Long> ids;

    @BeforeEach
    void popularBanco() {
        repository.deleteAll();
        List<AtaqueCibernetico> ataques = List.of(
                ataque(TipoAtaque.MALWARE, NivelSeveridade.ALTO, Protocolo.TCP, AcaoTomada.BLOQUEADO, "2023-01-10", 90.0, "10.0.0.1"),
                ataque(TipoAtaque.MALWARE, NivelSeveridade.BAIXO, Protocolo.UDP, AcaoTomada.REGISTRADO, "2023-02-10", 20.0, "10.0.0.2"),
                ataque(TipoAtaque.DDOS, NivelSeveridade.ALTO, Protocolo.TCP, AcaoTomada.BLOQUEADO, "2023-03-10", 75.5, "10.0.1.1"),
                ataque(TipoAtaque.DDOS, NivelSeveridade.MEDIO, Protocolo.ICMP, AcaoTomada.IGNORADO, "2022-04-10", 50.0, "192.168.0.1"),
                ataque(TipoAtaque.DDOS, NivelSeveridade.ALTO, Protocolo.UDP, AcaoTomada.REGISTRADO, "2022-05-10", 99.9, "192.168.0.2"),
                ataque(TipoAtaque.INTRUSAO, NivelSeveridade.BAIXO, Protocolo.TCP, AcaoTomada.IGNORADO, "2021-06-10", 5.0, "172.16.0.1"),
                ataque(TipoAtaque.INTRUSAO, NivelSeveridade.MEDIO, Protocolo.TCP, AcaoTomada.BLOQUEADO, "2021-07-10", 60.0, "172.16.0.2"),
                ataque(TipoAtaque.INTRUSAO, NivelSeveridade.ALTO, Protocolo.ICMP, AcaoTomada.BLOQUEADO, "2023-08-10", 80.0, "10.0.2.1"));
        ids = new ArrayList<>();
        for (AtaqueCibernetico a : ataques) {
            ids.add(repository.save(a).getId());
        }
    }

    protected static AtaqueCibernetico ataque(TipoAtaque tipo, NivelSeveridade severidade, Protocolo protocolo,
                                              AcaoTomada acao, String data, double pontuacao, String ipOrigem) {
        return new AtaqueCibernetico(LocalDateTime.parse(data + "T12:00:00"), ipOrigem, "8.8.8.8", 40000, 443,
                protocolo, 512, TipoPacote.DADOS, TipoTrafego.HTTP, "payload " + ipOrigem, null, pontuacao, null,
                tipo, "Known Pattern A", acao, severidade, "Usuario " + ipOrigem, "Mozilla/5.0", "Segment A",
                "Porto Alegre, RS", null, null, null, OrigemLog.SERVIDOR);
    }

    /** Tokens obtidos no login, reaproveitados entre os testes (o BCrypt do login é lento de propósito). */
    private static final Map<String, String> TOKENS = new ConcurrentHashMap<>();

    /** Faz POST /api/auth/login e devolve o token JWT. */
    protected String login(String usuario, String senha) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("{\"usuario\": \"%s\", \"senha\": \"%s\"}".formatted(usuario, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    protected static RequestPostProcessor bearer(String token) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    private RequestPostProcessor comLogin(String usuario, String senha) {
        return bearer(TOKENS.computeIfAbsent(usuario, u -> {
            try {
                return login(usuario, senha);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }));
    }

    protected RequestPostProcessor admin() {
        return comLogin("admin", "admin123");
    }

    protected RequestPostProcessor analista() {
        return comLogin("analista", "analista123");
    }

    /** JSON válido para POST/PUT. */
    protected static String jsonAtaque(String ipOrigem, double pontuacao) {
        return """
                {
                  "dataHora": "2023-05-30T06:33:58",
                  "ipOrigem": "%s",
                  "ipDestino": "84.9.164.252",
                  "portaOrigem": 31225,
                  "portaDestino": 17616,
                  "protocolo": "ICMP",
                  "tamanhoPacote": 503,
                  "tipoPacote": "DADOS",
                  "tipoTrafego": "HTTP",
                  "dadosPayload": "Qui natus odio asperiores nam.",
                  "indicadoresMalware": "IoC Detected",
                  "pontuacaoAnomalia": %s,
                  "tipoAtaque": "MALWARE",
                  "assinaturaAtaque": "Known Pattern B",
                  "acaoTomada": "REGISTRADO",
                  "nivelSeveridade": "BAIXO",
                  "informacoesUsuario": "Reyansh Dugal",
                  "informacoesDispositivo": "Mozilla/5.0 (compatible; MSIE 8.0; Windows NT 6.2; Trident/5.0)",
                  "segmentoRede": "Segment A",
                  "geolocalizacao": "Jamshedpur, Sikkim",
                  "informacoesProxy": "150.9.97.135",
                  "logsFirewall": "Log Data",
                  "origemLog": "SERVIDOR"
                }""".formatted(ipOrigem, pontuacao);
    }
}
