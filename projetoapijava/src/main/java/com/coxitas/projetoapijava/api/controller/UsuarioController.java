package com.coxitas.projetoapijava.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Usuário")
public class UsuarioController {

    public record UsuarioResponse(String usuario, List<String> perfis) {
    }

    @GetMapping("/api/eu")
    @Operation(summary = "Usuário autenticado e seus perfis (usado pela página web no login)")
    public UsuarioResponse eu(Authentication auth) {
        List<String> perfis = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_")) // ignora autoridades técnicas (ex.: FACTOR_PASSWORD)
                .map(a -> a.substring("ROLE_".length()))
                .sorted()
                .toList();
        return new UsuarioResponse(auth.getName(), perfis);
    }
}
