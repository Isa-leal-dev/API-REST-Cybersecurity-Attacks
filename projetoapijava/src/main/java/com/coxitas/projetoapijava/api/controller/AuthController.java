package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.seguranca.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login: troca usuário e senha por um token JWT. */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public record LoginRequest(@NotBlank(message = "{validacao.obrigatorio}") String usuario,
                               @NotBlank(message = "{validacao.obrigatorio}") String senha) {
    }

    @PostMapping("/login")
    @SecurityRequirements // público
    @Operation(summary = "Autentica e devolve um token JWT",
            description = "Envie o token nas demais requisições: Authorization: Bearer <token>")
    @ApiResponse(responseCode = "401", description = "Usuário ou senha inválidos")
    public JwtService.Token login(@Valid @RequestBody LoginRequest login) {
        var autenticacao = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(login.usuario(), login.senha()));
        return jwtService.emitir(autenticacao);
    }
}
