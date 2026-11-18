package com.coxitas.projetoapijava.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação OpenAPI 3 (Swagger UI em /swagger-ui.html, JSON em /v3/api-docs). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Ataques Cibernéticos")
                        .version("1.0.0")
                        .description("""
                                Consulta, filtra e gerencia os ataques importados do dataset Cyber Security Attacks (Kaggle).

                                **Autenticação:** JWT. Faça `POST /api/auth/login` com `{"usuario": "...", "senha": "..."}`, \
                                copie o `token` da resposta e clique em **Authorize**. Perfis: ADMIN (tudo) e \
                                ANALISTA (leitura e relatórios); os usuários e senhas ficam no `.env`.

                                **Idioma:** envie `Accept-Language: en` ou `?lang=en` para mensagens em inglês."""))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
