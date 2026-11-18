package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.api.erro.Mensagens;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

/** Etapa 01: endpoint público que responde a uma requisição HTTP. */
@RestController
@RequestMapping("/api/status")
@Tag(name = "Status")
public class StatusController {

    private final Mensagens mensagens;

    public StatusController(Mensagens mensagens) {
        this.mensagens = mensagens;
    }

    public record StatusResponse(String status, String mensagem, OffsetDateTime horario) {
    }

    @GetMapping
    @SecurityRequirements // público
    @Operation(summary = "Verifica se a API está no ar (não exige autenticação)")
    public StatusResponse status() {
        return new StatusResponse("UP", mensagens.get("app.status.mensagem"), OffsetDateTime.now());
    }
}
