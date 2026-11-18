package com.coxitas.projetoapijava.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Configurações de segurança (prefixo {@code app.seguranca}). Não há senha nem segredo padrão no código:
 * os valores vêm do {@code .env} (modelo em {@code .env.example}) ou de variáveis de ambiente, e a aplicação
 * não sobe se faltar algum.
 *
 * @param admin    perfil ADMIN: leitura, escrita, exclusão, importação e relatórios
 * @param analista perfil ANALISTA: leitura, estatísticas e relatórios
 * @param jwt      assinatura e validade dos tokens
 */
@ConfigurationProperties(prefix = "app.seguranca")
public record SegurancaProperties(Usuario admin, Usuario analista, Jwt jwt) {

    public SegurancaProperties {
        exigirTexto(admin == null ? null : admin.usuario(), "ADMIN_USUARIO");
        exigirTexto(admin == null ? null : admin.senha(), "ADMIN_SENHA");
        exigirTexto(analista == null ? null : analista.usuario(), "ANALISTA_USUARIO");
        exigirTexto(analista == null ? null : analista.senha(), "ANALISTA_SENHA");
        jwt = jwt == null ? new Jwt(null, null, null) : jwt;
    }

    public record Usuario(String usuario, String senha) {
    }

    /**
     * @param segredo   chave HMAC-SHA256 (no mínimo 32 bytes)
     * @param expiracao validade do token (padrão 2 h)
     * @param emissor   valor do claim {@code iss}
     */
    public record Jwt(String segredo, Duration expiracao, String emissor) {

        public Jwt {
            exigirTexto(segredo, "JWT_SEGREDO");
            if (segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
                throw new IllegalArgumentException(
                        "JWT_SEGREDO deve ter pelo menos 32 bytes (HS256). Gere um com: openssl rand -hex 32");
            }
            expiracao = expiracao == null ? Duration.ofHours(2) : expiracao;
            emissor = vazio(emissor) ? "api-ataques-ciberneticos" : emissor;
        }
    }

    private static void exigirTexto(String valor, String variavel) {
        if (vazio(valor)) {
            throw new IllegalArgumentException(variavel + " não configurado. Defina " + variavel
                    + " no arquivo .env (copie de .env.example) ou como variável de ambiente.");
        }
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
