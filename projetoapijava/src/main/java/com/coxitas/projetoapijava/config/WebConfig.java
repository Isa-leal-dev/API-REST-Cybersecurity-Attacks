package com.coxitas.projetoapijava.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;

/** Configurações da camada web. */
@Configuration
public class WebConfig {

    public static final int TAMANHO_MAXIMO_PAGINA = 100;

    /** Limita {@code ?size=} para evitar respostas gigantes (size=5000 vira 100). */
    @Bean
    public PageableHandlerMethodArgumentResolverCustomizer limitePaginacao() {
        return resolver -> resolver.setMaxPageSize(TAMANHO_MAXIMO_PAGINA);
    }
}
