package com.coxitas.projetoapijava.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Emite tokens JWT assinados com HMAC-SHA256. Claims:
 * <pre>
 * sub    nome do usuário          perfis  ["ADMIN", "ANALISTA"]
 * iss    emissor da API           iat/exp emissão e expiração
 * </pre>
 * A validação (assinatura, expiração, emissor) é feita pelo Spring Security em cada requisição.
 */
@Service
public class JwtService {

    /** Nome do claim com os perfis; convertido em ROLE_* pelo {@code SecurityConfig}. */
    public static final String CLAIM_PERFIS = "perfis";

    private final JwtEncoder encoder;
    private final SegurancaProperties.Jwt config;

    public JwtService(JwtEncoder encoder, SegurancaProperties properties) {
        this.encoder = encoder;
        this.config = properties.jwt();
    }

    public record Token(String token, String tipo, Instant expiraEm, String usuario, List<String> perfis) {
    }

    /** Token para um usuário já autenticado (login com usuário e senha). */
    public Token emitir(Authentication autenticacao) {
        List<String> perfis = autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .sorted()
                .toList();
        return emitir(autenticacao.getName(), perfis, Instant.now());
    }

    /** Visível para testes (ex.: gerar um token já expirado). */
    public Token emitir(String usuario, Collection<String> perfis, Instant emitidoEm) {
        Instant expiraEm = emitidoEm.plus(config.expiracao());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(config.emissor())
                .subject(usuario)
                .issuedAt(emitidoEm)
                .expiresAt(expiraEm)
                .claim(CLAIM_PERFIS, List.copyOf(perfis))
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new Token(token, "Bearer", expiraEm, usuario, List.copyOf(perfis));
    }
}
