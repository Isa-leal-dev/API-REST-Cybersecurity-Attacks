package com.coxitas.projetoapijava.seguranca;

import com.coxitas.projetoapijava.api.erro.Mensagens;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Respostas 401 (não autenticado) e 403 (sem permissão) no mesmo formato ProblemDetail da API,
 * traduzidas. Esses erros acontecem nos filtros do Spring Security, antes dos controllers.
 */
@Component
public class ProblemaSegurancaHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final Mensagens mensagens;
    private final LocaleResolver localeResolver;
    private final JsonMapper jsonMapper;

    public ProblemaSegurancaHandler(Mensagens mensagens, LocaleResolver localeResolver, JsonMapper jsonMapper) {
        this.mensagens = mensagens;
        this.localeResolver = localeResolver;
        this.jsonMapper = jsonMapper;
    }

    /** 401: sem token, ou token inválido/expirado (RFC 6750: WWW-Authenticate: Bearer). */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        boolean tokenInvalido = e instanceof OAuth2AuthenticationException;
        response.setHeader("WWW-Authenticate", tokenInvalido
                ? "Bearer error=\"invalid_token\", error_description=\"token invalido ou expirado\""
                : "Bearer");
        escrever(request, response, HttpStatus.UNAUTHORIZED, tokenInvalido ? "erro.token-invalido" : "erro.nao-autenticado");
    }

    /** 403. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        escrever(request, response, HttpStatus.FORBIDDEN, "erro.acesso-negado");
    }

    private void escrever(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String codigo)
            throws IOException {
        Locale locale = localeResolver.resolveLocale(request);
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("type", "about:blank");
        corpo.put("title", mensagens.get(locale, "erro.titulo." + status.value()));
        corpo.put("status", status.value());
        corpo.put("detail", mensagens.get(locale, codigo));
        corpo.put("instance", request.getRequestURI());
        corpo.put("codigo", codigo);
        corpo.put("timestamp", OffsetDateTime.now().toString());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(response.getOutputStream(), corpo);
    }
}
