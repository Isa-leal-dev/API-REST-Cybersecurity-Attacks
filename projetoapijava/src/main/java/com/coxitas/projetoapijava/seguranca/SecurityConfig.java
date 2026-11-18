package com.coxitas.projetoapijava.seguranca;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static com.coxitas.projetoapijava.seguranca.Perfis.ADMIN;
import static com.coxitas.projetoapijava.seguranca.Perfis.ANALISTA;

/**
 * Autenticação com JWT (stateless) e autorização por perfil.
 * <ol>
 *     <li>{@code POST /api/auth/login} com usuário e senha → token JWT assinado (HS256)</li>
 *     <li>Demais requisições: cabeçalho {@code Authorization: Bearer <token>}</li>
 * </ol>
 * <pre>
 * Público ............ página web, Swagger/OpenAPI, GET /api/status, GET /api/i18n, POST /api/auth/login
 * ANALISTA ou ADMIN .. GET /api/**, POST /api/relatorios
 * ADMIN .............. POST/PUT/DELETE em /api/ataques/**, POST /api/importacao
 * </pre>
 * CSRF fica desabilitado porque não há cookie de sessão: o token vai em um cabeçalho que o navegador não envia sozinho.
 */
@Configuration
@EnableConfigurationProperties(SegurancaProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, ProblemaSegurancaHandler problemas,
                                       JwtDecoder jwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(conversorDePerfis()))
                        .authenticationEntryPoint(problemas)
                        .accessDeniedHandler(problemas))
                .exceptionHandling(e -> e.authenticationEntryPoint(problemas).accessDeniedHandler(problemas))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/status", "/api/i18n").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(ANALISTA, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/relatorios").hasAnyRole(ANALISTA, ADMIN)
                        .requestMatchers("/api/**").hasRole(ADMIN)
                        .anyRequest().permitAll()); // fora de /api só há arquivos estáticos
        return http.build();
    }

    /** Claim "perfis": ["ADMIN"] → autoridade ROLE_ADMIN (usada por hasRole). */
    private static JwtAuthenticationConverter conversorDePerfis() {
        JwtGrantedAuthoritiesConverter perfis = new JwtGrantedAuthoritiesConverter();
        perfis.setAuthoritiesClaimName(JwtService.CLAIM_PERFIS);
        perfis.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(perfis);
        return conversor;
    }

    // ------------------------------------------------------------------ JWT

    private static SecretKey chave(SegurancaProperties props) {
        return new SecretKeySpec(props.jwt().segredo().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SegurancaProperties props) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave(props)));
    }

    /** Valida assinatura HS256, expiração (com 60 s de tolerância) e emissor. */
    @Bean
    public JwtDecoder jwtDecoder(SegurancaProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave(props)).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), new JwtIssuerValidator(props.jwt().emissor())));
        return decoder;
    }

    // ------------------------------------------------------------------ usuários

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // BCrypt
    }

    @Bean
    public UserDetailsService usuarios(SegurancaProperties props, PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername(props.admin().usuario()).password(encoder.encode(props.admin().senha()))
                        .roles(ADMIN, ANALISTA).build(),
                User.withUsername(props.analista().usuario()).password(encoder.encode(props.analista().senha()))
                        .roles(ANALISTA).build());
    }

    /** Usado pelo login: confere usuário e senha (BCrypt) uma única vez, antes de emitir o token. */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(usuarios);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
}
