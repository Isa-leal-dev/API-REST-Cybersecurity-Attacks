package com.coxitas.projetoapijava.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * Idioma da requisição: parâmetro {@code ?lang=en} (prioridade) ou cabeçalho {@code Accept-Language}.
 * Idiomas suportados: português (padrão) e inglês.
 */
@Configuration
public class IdiomaConfig {

    public static final Locale PORTUGUES = Locale.of("pt", "BR");
    public static final List<Locale> SUPORTADOS = List.of(PORTUGUES, Locale.ENGLISH);

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver() {
            @Override
            public Locale resolveLocale(HttpServletRequest request) {
                String lang = request.getParameter("lang");
                if (lang != null && !lang.isBlank()) {
                    return suportado(Locale.forLanguageTag(lang.strip()));
                }
                return super.resolveLocale(request);
            }
        };
        resolver.setSupportedLocales(SUPORTADOS);
        resolver.setDefaultLocale(PORTUGUES);
        return resolver;
    }

    /** Mapeia qualquer variante (en-US, pt-PT...) para um idioma suportado, ou o padrão. */
    public static Locale suportado(Locale pedido) {
        return SUPORTADOS.stream()
                .filter(l -> l.getLanguage().equals(pedido.getLanguage()))
                .findFirst()
                .orElse(PORTUGUES);
    }
}
