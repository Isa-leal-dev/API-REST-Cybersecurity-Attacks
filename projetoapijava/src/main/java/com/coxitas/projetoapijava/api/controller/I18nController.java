package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.config.IdiomaConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.LocaleResolver;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.TreeMap;

/**
 * Textos da página web no idioma pedido, lidos com {@link ResourceBundle} (Java i18n) dos mesmos
 * arquivos messages*.properties usados nas mensagens de erro da API.
 */
@RestController
@RequestMapping("/api/i18n")
@Tag(name = "Internacionalização")
public class I18nController {

    private static final String[] PREFIXOS = {"web.", "enum."};

    private final LocaleResolver localeResolver;

    public I18nController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    public record TraducoesResponse(String idioma, Map<String, String> mensagens) {
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Textos da interface web (use ?lang=pt-BR ou ?lang=en)")
    public ResponseEntity<TraducoesResponse> traducoes(HttpServletRequest request) {
        Locale locale = IdiomaConfig.suportado(localeResolver.resolveLocale(request));
        // sem fallback para o idioma do sistema operacional: pt-BR cai em messages.properties (padrão)
        ResourceBundle bundle = ResourceBundle.getBundle("messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        Map<String, String> mensagens = new TreeMap<>();
        for (String chave : bundle.keySet()) {
            for (String prefixo : PREFIXOS) {
                if (chave.startsWith(prefixo)) {
                    mensagens.put(chave, bundle.getString(chave));
                }
            }
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
                .body(new TraducoesResponse(locale.toLanguageTag(), mensagens));
    }
}
